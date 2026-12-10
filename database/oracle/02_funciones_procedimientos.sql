-- =====================================================================
-- PequeGest - Script 02: Funciones y procedimientos almacenados
-- (fuera del package; se pueden usar desde SQL, PL/SQL y la aplicación)
-- =====================================================================

-- ---------------------------------------------------------------------
-- FUNCIÓN CON PARÁMETROS: edad en meses de un niño.
-- Se usa en sentencias SQL (listado de niños) y en la app.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_edad_meses (p_fecha_nacimiento IN DATE)
RETURN NUMBER
IS
BEGIN
  IF p_fecha_nacimiento IS NULL OR p_fecha_nacimiento > SYSDATE THEN
    RETURN NULL;
  END IF;
  RETURN TRUNC(MONTHS_BETWEEN(SYSDATE, p_fecha_nacimiento));
END fn_edad_meses;
/

-- ---------------------------------------------------------------------
-- FUNCIÓN SIN PARÁMETROS: total de niños que ocupan cupo (no retirados).
-- Ejemplo SQL: SELECT fn_total_ninos_activos FROM dual;
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_total_ninos_activos
RETURN NUMBER
IS
  v_total NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_total FROM nino WHERE estado <> 'RETIRADO';
  RETURN v_total;
END fn_total_ninos_activos;
/

-- ---------------------------------------------------------------------
-- PROCEDIMIENTO CON PARÁMETROS: registra (o corrige) la asistencia de un día.
-- Excepciones definidas por el usuario + predefinida NO_DATA_FOUND.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_registrar_asistencia (
  p_id_nino   IN NUMBER,
  p_fecha     IN DATE,
  p_presente  IN CHAR
)
IS
  v_estado          nino.estado%TYPE;
  e_valor_invalido  EXCEPTION;
  e_fin_de_semana   EXCEPTION;
BEGIN
  IF p_presente NOT IN ('S', 'N') OR p_presente IS NULL THEN
    RAISE e_valor_invalido;
  END IF;

  IF TO_CHAR(p_fecha, 'DY', 'NLS_DATE_LANGUAGE=ENGLISH') IN ('SAT', 'SUN') THEN
    RAISE e_fin_de_semana;
  END IF;

  -- Si el niño no existe, Oracle lanza NO_DATA_FOUND
  SELECT estado INTO v_estado FROM nino WHERE id_nino = p_id_nino;

  MERGE INTO asistencia a
  USING (SELECT p_id_nino AS id_nino, TRUNC(p_fecha) AS fecha FROM dual) s
     ON (a.id_nino = s.id_nino AND a.fecha = s.fecha)
  WHEN MATCHED THEN
    UPDATE SET a.presente = p_presente
  WHEN NOT MATCHED THEN
    INSERT (id_nino, fecha, presente) VALUES (s.id_nino, s.fecha, p_presente);

EXCEPTION
  WHEN e_valor_invalido THEN
    RAISE_APPLICATION_ERROR(-20040, 'El valor de presente debe ser S o N');
  WHEN e_fin_de_semana THEN
    RAISE_APPLICATION_ERROR(-20041, 'No se registra asistencia en fines de semana');
  WHEN NO_DATA_FOUND THEN
    RAISE_APPLICATION_ERROR(-20042, 'No existe el niño con id ' || p_id_nino);
END sp_registrar_asistencia;
/

-- ---------------------------------------------------------------------
-- PROCEDIMIENTO SIN PARÁMETROS: actualiza el estado ACTIVO/MOROSO de cada
-- niño según el último periodo procesado en RESUMEN_MENSUAL.
-- Usa un cursor explícito SIN parámetros.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_actualizar_morosos
IS
  CURSOR c_ultimo_periodo IS
    SELECT r.id_nino, r.meses_adeudados, n.estado
      FROM resumen_mensual r
      JOIN nino n ON n.id_nino = r.id_nino
     WHERE r.anio * 100 + r.mes = (SELECT MAX(anio * 100 + mes) FROM resumen_mensual)
       AND n.estado <> 'RETIRADO';

  v_hay_proceso  NUMBER;
  v_a_moroso     NUMBER := 0;
  v_a_activo     NUMBER := 0;
  e_sin_proceso  EXCEPTION;
BEGIN
  SELECT COUNT(*) INTO v_hay_proceso FROM resumen_mensual;
  IF v_hay_proceso = 0 THEN
    RAISE e_sin_proceso;
  END IF;

  FOR r IN c_ultimo_periodo LOOP
    IF r.meses_adeudados >= 3 AND r.estado = 'ACTIVO' THEN
      UPDATE nino SET estado = 'MOROSO' WHERE id_nino = r.id_nino;
      v_a_moroso := v_a_moroso + 1;
    ELSIF r.meses_adeudados < 3 AND r.estado = 'MOROSO' THEN
      UPDATE nino SET estado = 'ACTIVO' WHERE id_nino = r.id_nino;
      v_a_activo := v_a_activo + 1;
    END IF;
  END LOOP;

  DBMS_OUTPUT.PUT_LINE('Pasaron a MOROSO: ' || v_a_moroso || ' | Volvieron a ACTIVO: ' || v_a_activo);
EXCEPTION
  WHEN e_sin_proceso THEN
    RAISE_APPLICATION_ERROR(-20050, 'Primero debe ejecutar el proceso mensual (PKG_JARDIN.SP_GENERAR_RESUMEN)');
END sp_actualizar_morosos;
/
