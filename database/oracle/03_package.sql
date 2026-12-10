-- =====================================================================
-- PequeGest - Script 03: Package PKG_JARDIN
-- Proceso mensual de asistencia, mensualidades y morosidad.
--   * Spec  = elementos PÚBLICOS (los usa la app, SQL y otros programas)
--   * Body  = elementos PRIVADOS (tipos RECORD/VARRAY, constantes de negocio,
--             funciones auxiliares y log de errores)
-- =====================================================================

CREATE OR REPLACE PACKAGE pkg_jardin IS

  -- Año parvulario: marzo a diciembre
  c_mes_inicio CONSTANT NUMBER := 3;
  c_mes_fin    CONSTANT NUMBER := 12;

  -- Funciones públicas (se pueden usar en sentencias SQL)
  FUNCTION fn_dias_habiles   (p_anio IN NUMBER, p_mes IN NUMBER) RETURN NUMBER;
  FUNCTION fn_dias_asistidos (p_id_nino IN NUMBER, p_anio IN NUMBER, p_mes IN NUMBER) RETURN NUMBER;
  FUNCTION fn_pct_asistencia (p_id_nino IN NUMBER, p_anio IN NUMBER, p_mes IN NUMBER) RETURN NUMBER;
  FUNCTION fn_meses_adeudados(p_id_nino IN NUMBER, p_anio IN NUMBER, p_mes IN NUMBER) RETURN NUMBER;

  -- Procedimientos públicos
  PROCEDURE sp_registrar_pago (p_id_nino IN NUMBER, p_anio IN NUMBER, p_mes IN NUMBER, p_monto IN NUMBER);
  PROCEDURE sp_generar_resumen(p_anio IN NUMBER, p_mes IN NUMBER);

END pkg_jardin;
/

CREATE OR REPLACE PACKAGE BODY pkg_jardin IS

  -- =================================================================
  -- ELEMENTOS PRIVADOS (no visibles fuera del package)
  -- =================================================================
  c_pct_desc_hermano  CONSTANT NUMBER := 0.10;  -- 10% de descuento por hermano
  c_pct_recargo       CONSTANT NUMBER := 0.02;  -- 2% de recargo por cada mes adeudado
  c_pct_asist_baja    CONSTANT NUMBER := 60;    -- bajo 60% se marca asistencia baja
  c_meses_moroso      CONSTANT NUMBER := 3;     -- desde 3 meses adeudados es moroso

  -- VARRAY: monto pagado en cada uno de los 12 meses del año (0 = impago)
  TYPE t_pagos_anio IS VARRAY(12) OF NUMBER;

  -- RECORD: fila de trabajo del proceso mensual para un niño
  TYPE r_resumen_nino IS RECORD (
    id_nino          nino.id_nino%TYPE,
    nombre           nino.nombre%TYPE,
    rut_apoderado    nino.rut_apoderado%TYPE,
    fecha_matricula  nino.fecha_matricula%TYPE,
    dias_asistidos   NUMBER,
    pct_asistencia   NUMBER,
    meses_adeudados  NUMBER,
    descuento        NUMBER,
    deuda_anterior   NUMBER,
    recargo          NUMBER,
    total_a_pagar    NUMBER,
    observacion      VARCHAR2(120)
  );

  -- Variable privada de estado
  g_total_procesados NUMBER := 0;

  -- Log de errores en transacción autónoma: queda guardado aunque el proceso haga ROLLBACK
  PROCEDURE sp_log_error (p_proceso IN VARCHAR2, p_referencia IN VARCHAR2, p_mensaje IN VARCHAR2) IS
    PRAGMA AUTONOMOUS_TRANSACTION;
  BEGIN
    INSERT INTO error_proceso (proceso, referencia, mensaje)
    VALUES (p_proceso, p_referencia, SUBSTR(p_mensaje, 1, 400));
    COMMIT;
  END sp_log_error;

  FUNCTION fn_inicio_mes (p_anio IN NUMBER, p_mes IN NUMBER) RETURN DATE IS
  BEGIN
    RETURN TO_DATE(p_anio || LPAD(p_mes, 2, '0') || '01', 'YYYYMMDD');
  END fn_inicio_mes;

  -- Carga los pagos de un año en un VARRAY usando un cursor CON parámetros
  FUNCTION fn_cargar_pagos (p_id_nino IN NUMBER, p_anio IN NUMBER) RETURN t_pagos_anio IS
    CURSOR c_pagos (cp_id_nino NUMBER, cp_anio NUMBER) IS
      SELECT mes, monto FROM pago WHERE id_nino = cp_id_nino AND anio = cp_anio;
    v_pagos t_pagos_anio := t_pagos_anio(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
  BEGIN
    FOR r_pago IN c_pagos(p_id_nino, p_anio) LOOP
      v_pagos(r_pago.mes) := r_pago.monto;
    END LOOP;
    RETURN v_pagos;
  END fn_cargar_pagos;

  -- Descuento por hermano: aplica al niño si su apoderado tiene otro hijo
  -- matriculado antes (id menor) que no esté retirado
  FUNCTION fn_descuento_hermano (p_id_nino IN NUMBER, p_rut_apoderado IN VARCHAR2,
                                 p_mensualidad IN NUMBER) RETURN NUMBER IS
    v_hermanos_previos NUMBER;
  BEGIN
    SELECT COUNT(*) INTO v_hermanos_previos
      FROM nino
     WHERE rut_apoderado = p_rut_apoderado
       AND id_nino < p_id_nino
       AND estado <> 'RETIRADO';

    IF v_hermanos_previos > 0 THEN
      RETURN ROUND(p_mensualidad * c_pct_desc_hermano);
    END IF;
    RETURN 0;
  END fn_descuento_hermano;

  -- =================================================================
  -- ELEMENTOS PÚBLICOS
  -- =================================================================
  FUNCTION fn_dias_habiles (p_anio IN NUMBER, p_mes IN NUMBER) RETURN NUMBER IS
    v_inicio DATE := fn_inicio_mes(p_anio, p_mes);
    v_dias   NUMBER := 0;
  BEGIN
    FOR i IN 0 .. (LAST_DAY(v_inicio) - v_inicio) LOOP
      IF TO_CHAR(v_inicio + i, 'DY', 'NLS_DATE_LANGUAGE=ENGLISH') NOT IN ('SAT', 'SUN') THEN
        v_dias := v_dias + 1;
      END IF;
    END LOOP;
    RETURN v_dias;
  END fn_dias_habiles;

  FUNCTION fn_dias_asistidos (p_id_nino IN NUMBER, p_anio IN NUMBER, p_mes IN NUMBER) RETURN NUMBER IS
    v_inicio DATE := fn_inicio_mes(p_anio, p_mes);
    v_dias   NUMBER;
  BEGIN
    SELECT COUNT(*) INTO v_dias
      FROM asistencia
     WHERE id_nino = p_id_nino
       AND presente = 'S'
       AND fecha >= v_inicio
       AND fecha <  ADD_MONTHS(v_inicio, 1);
    RETURN v_dias;
  END fn_dias_asistidos;

  FUNCTION fn_pct_asistencia (p_id_nino IN NUMBER, p_anio IN NUMBER, p_mes IN NUMBER) RETURN NUMBER IS
  BEGIN
    RETURN ROUND(fn_dias_asistidos(p_id_nino, p_anio, p_mes)
                 / fn_dias_habiles(p_anio, p_mes) * 100, 2);
  EXCEPTION
    WHEN ZERO_DIVIDE THEN   -- excepción predefinida de Oracle
      RETURN 0;
  END fn_pct_asistencia;

  FUNCTION fn_meses_adeudados (p_id_nino IN NUMBER, p_anio IN NUMBER, p_mes IN NUMBER) RETURN NUMBER IS
    v_pagos       t_pagos_anio;
    v_fecha_mat   nino.fecha_matricula%TYPE;
    v_mes_desde   NUMBER;
    v_adeudados   NUMBER := 0;
  BEGIN
    SELECT fecha_matricula INTO v_fecha_mat FROM nino WHERE id_nino = p_id_nino;

    IF EXTRACT(YEAR FROM v_fecha_mat) > p_anio THEN
      RETURN 0;
    ELSIF EXTRACT(YEAR FROM v_fecha_mat) = p_anio THEN
      v_mes_desde := GREATEST(c_mes_inicio, EXTRACT(MONTH FROM v_fecha_mat));
    ELSE
      v_mes_desde := c_mes_inicio;
    END IF;

    v_pagos := fn_cargar_pagos(p_id_nino, p_anio);

    -- Se revisan los meses ANTERIORES al periodo consultado
    FOR m IN v_mes_desde .. p_mes - 1 LOOP
      IF v_pagos(m) = 0 THEN
        v_adeudados := v_adeudados + 1;
      END IF;
    END LOOP;
    RETURN v_adeudados;
  EXCEPTION
    WHEN NO_DATA_FOUND THEN   -- el niño no existe
      RETURN 0;
  END fn_meses_adeudados;

  PROCEDURE sp_registrar_pago (p_id_nino IN NUMBER, p_anio IN NUMBER, p_mes IN NUMBER, p_monto IN NUMBER) IS
    v_estado          nino.estado%TYPE;
    e_mes_fuera_rango EXCEPTION;
    e_nino_retirado   EXCEPTION;
  BEGIN
    IF p_mes NOT BETWEEN c_mes_inicio AND c_mes_fin THEN
      RAISE e_mes_fuera_rango;
    END IF;

    SELECT estado INTO v_estado FROM nino WHERE id_nino = p_id_nino;

    IF v_estado = 'RETIRADO' THEN
      RAISE e_nino_retirado;
    END IF;

    INSERT INTO pago (id_nino, anio, mes, monto, fecha_pago)
    VALUES (p_id_nino, p_anio, p_mes, p_monto, SYSDATE);
  EXCEPTION
    WHEN e_mes_fuera_rango THEN
      RAISE_APPLICATION_ERROR(-20023, 'Solo se registran mensualidades de marzo a diciembre');
    WHEN e_nino_retirado THEN
      RAISE_APPLICATION_ERROR(-20022, 'El niño ' || p_id_nino || ' está retirado, no se registran pagos');
    WHEN NO_DATA_FOUND THEN
      RAISE_APPLICATION_ERROR(-20021, 'No existe el niño con id ' || p_id_nino);
    WHEN DUP_VAL_ON_INDEX THEN
      RAISE_APPLICATION_ERROR(-20020, 'La mensualidad ' || p_mes || '/' || p_anio || ' ya está pagada');
  END sp_registrar_pago;

  -- -----------------------------------------------------------------
  -- PROCESO MENSUAL: loop de niveles (cursor SIN parámetros) y, dentro,
  -- loop de niños del nivel (cursor CON parámetros). Genera RESUMEN_MENSUAL
  -- (detalle por niño) y RESUMEN_NIVEL (consolidado por nivel).
  -- -----------------------------------------------------------------
  PROCEDURE sp_generar_resumen (p_anio IN NUMBER, p_mes IN NUMBER) IS
    CURSOR c_niveles IS
      SELECT id_nivel, nombre, valor_mensualidad
        FROM nivel
       ORDER BY id_nivel;

    CURSOR c_ninos (cp_id_nivel NUMBER, cp_fin_periodo DATE) IS
      SELECT id_nino, nombre, rut_apoderado, fecha_matricula
        FROM nino
       WHERE id_nivel = cp_id_nivel
         AND estado <> 'RETIRADO'
         AND fecha_matricula < cp_fin_periodo
       ORDER BY id_nino;

    v_res              r_resumen_nino;
    v_inicio           DATE;
    v_dias_habiles     NUMBER;
    v_registros_asist  NUMBER;
    -- acumuladores por nivel
    v_total_ninos      NUMBER;
    v_suma_pct         NUMBER;
    v_morosos          NUMBER;
    v_facturado        NUMBER;

    e_periodo_invalido EXCEPTION;
    e_sin_asistencia   EXCEPTION;
  BEGIN
    IF p_anio IS NULL OR p_mes IS NULL OR p_mes NOT BETWEEN c_mes_inicio AND c_mes_fin THEN
      RAISE e_periodo_invalido;
    END IF;

    v_inicio := fn_inicio_mes(p_anio, p_mes);
    IF v_inicio > TRUNC(SYSDATE, 'MM') THEN
      RAISE e_periodo_invalido;   -- no se procesan meses futuros
    END IF;

    -- El proceso se puede re-ejecutar: se borra lo generado antes para ese periodo
    DELETE FROM resumen_mensual WHERE anio = p_anio AND mes = p_mes;
    DELETE FROM resumen_nivel   WHERE anio = p_anio AND mes = p_mes;

    g_total_procesados := 0;
    v_dias_habiles := fn_dias_habiles(p_anio, p_mes);

    FOR r_niv IN c_niveles LOOP                                   -- LOOP 1: niveles
      v_total_ninos := 0;
      v_suma_pct    := 0;
      v_morosos     := 0;
      v_facturado   := 0;

      OPEN c_ninos(r_niv.id_nivel, ADD_MONTHS(v_inicio, 1));
      LOOP                                                        -- LOOP 2: niños del nivel
        FETCH c_ninos INTO v_res.id_nino, v_res.nombre, v_res.rut_apoderado, v_res.fecha_matricula;
        EXIT WHEN c_ninos%NOTFOUND;

        v_res.observacion := NULL;

        -- Bloque anidado: si un niño no tiene asistencia se registra el error
        -- y el proceso continúa con el siguiente
        BEGIN
          SELECT COUNT(*) INTO v_registros_asist
            FROM asistencia
           WHERE id_nino = v_res.id_nino
             AND fecha >= v_inicio
             AND fecha <  ADD_MONTHS(v_inicio, 1);

          IF v_registros_asist = 0 THEN
            RAISE e_sin_asistencia;
          END IF;

          v_res.dias_asistidos := fn_dias_asistidos(v_res.id_nino, p_anio, p_mes);
          v_res.pct_asistencia := fn_pct_asistencia(v_res.id_nino, p_anio, p_mes);
        EXCEPTION
          WHEN e_sin_asistencia THEN
            v_res.dias_asistidos := 0;
            v_res.pct_asistencia := 0;
            v_res.observacion    := 'SIN REGISTRO DE ASISTENCIA';
            sp_log_error('PKG_JARDIN.SP_GENERAR_RESUMEN', 'NINO ' || v_res.id_nino,
                         'No hay asistencia registrada para ' || v_res.nombre || ' en ' || p_mes || '/' || p_anio);
        END;

        -- Cálculos de negocio
        v_res.meses_adeudados := fn_meses_adeudados(v_res.id_nino, p_anio, p_mes);
        v_res.descuento       := fn_descuento_hermano(v_res.id_nino, v_res.rut_apoderado, r_niv.valor_mensualidad);
        v_res.deuda_anterior  := v_res.meses_adeudados * r_niv.valor_mensualidad;
        v_res.recargo         := ROUND(v_res.deuda_anterior * c_pct_recargo * v_res.meses_adeudados);
        v_res.total_a_pagar   := r_niv.valor_mensualidad - v_res.descuento
                                 + v_res.deuda_anterior + v_res.recargo;

        IF v_res.observacion IS NULL AND v_res.pct_asistencia < c_pct_asist_baja THEN
          v_res.observacion := 'ASISTENCIA BAJA';
        END IF;

        IF v_res.meses_adeudados >= c_meses_moroso THEN
          v_res.observacion := LTRIM(v_res.observacion || ' / MOROSO', ' /');
          v_morosos := v_morosos + 1;
        END IF;

        v_res.observacion := NVL(v_res.observacion, 'OK');

        INSERT INTO resumen_mensual (anio, mes, id_nino, nombre_nino, nombre_nivel, dias_habiles,
                                     dias_asistidos, pct_asistencia, meses_adeudados, mensualidad,
                                     descuento, deuda_anterior, recargo, total_a_pagar, observacion)
        VALUES (p_anio, p_mes, v_res.id_nino, v_res.nombre, r_niv.nombre, v_dias_habiles,
                v_res.dias_asistidos, v_res.pct_asistencia, v_res.meses_adeudados, r_niv.valor_mensualidad,
                v_res.descuento, v_res.deuda_anterior, v_res.recargo, v_res.total_a_pagar, v_res.observacion);

        v_total_ninos      := v_total_ninos + 1;
        v_suma_pct         := v_suma_pct + v_res.pct_asistencia;
        v_facturado        := v_facturado + v_res.total_a_pagar;
        g_total_procesados := g_total_procesados + 1;
      END LOOP;
      CLOSE c_ninos;

      IF v_total_ninos > 0 THEN
        INSERT INTO resumen_nivel (anio, mes, id_nivel, nombre_nivel, total_ninos,
                                   pct_asistencia_prom, ninos_morosos, total_facturado)
        VALUES (p_anio, p_mes, r_niv.id_nivel, r_niv.nombre, v_total_ninos,
                ROUND(v_suma_pct / v_total_ninos, 2), v_morosos, v_facturado);
      END IF;
    END LOOP;

    COMMIT;
    DBMS_OUTPUT.PUT_LINE('Proceso ' || p_mes || '/' || p_anio || ' OK. Niños procesados: ' || g_total_procesados);

  EXCEPTION
    WHEN e_periodo_invalido THEN
      sp_log_error('PKG_JARDIN.SP_GENERAR_RESUMEN', p_mes || '/' || p_anio, 'Periodo inválido');
      RAISE_APPLICATION_ERROR(-20010, 'Periodo inválido: solo meses de marzo a diciembre y que no sean futuros');
    WHEN OTHERS THEN
      IF c_ninos%ISOPEN THEN
        CLOSE c_ninos;
      END IF;
      ROLLBACK;
      sp_log_error('PKG_JARDIN.SP_GENERAR_RESUMEN', p_mes || '/' || p_anio, SQLERRM);
      RAISE;
  END sp_generar_resumen;

END pkg_jardin;
/
