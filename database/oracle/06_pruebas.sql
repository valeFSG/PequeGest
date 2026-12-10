-- =====================================================================
-- PequeGest - Script 06: Pruebas y validación (para el informe y la defensa)
-- Ejecutar con F5 (Ejecutar script) en SQL Developer.
-- =====================================================================
SET SERVEROUTPUT ON;

-- ---------------------------------------------------------------------
-- PRUEBA 1: Proceso mensual (package + cursores anidados + RECORD + VARRAY)
-- ---------------------------------------------------------------------
EXEC pkg_jardin.sp_generar_resumen(2026, 11);

SELECT id_nino, nombre_nino, nombre_nivel, dias_asistidos, dias_habiles, pct_asistencia,
       meses_adeudados, mensualidad, descuento, deuda_anterior, recargo, total_a_pagar, observacion
  FROM resumen_mensual
 WHERE anio = 2026 AND mes = 11
 ORDER BY nombre_nivel, id_nino;

SELECT * FROM resumen_nivel WHERE anio = 2026 AND mes = 11 ORDER BY id_nivel;

-- Se puede re-ejecutar el mismo periodo sin duplicar datos
EXEC pkg_jardin.sp_generar_resumen(2026, 10);

-- ---------------------------------------------------------------------
-- PRUEBA 2: Funciones usadas dentro de sentencias SQL
-- ---------------------------------------------------------------------
SELECT fn_total_ninos_activos AS ninos_activos,
       pkg_jardin.fn_dias_habiles(2026, 11) AS dias_habiles_nov
  FROM dual;

SELECT n.id_nino,
       n.nombre,
       fn_edad_meses(n.fecha_nacimiento)                    AS edad_meses,
       pkg_jardin.fn_dias_asistidos(n.id_nino, 2026, 11)    AS dias_asistidos,
       pkg_jardin.fn_pct_asistencia(n.id_nino, 2026, 11)    AS pct_asistencia,
       pkg_jardin.fn_meses_adeudados(n.id_nino, 2026, 11)   AS meses_adeudados
  FROM nino n
 ORDER BY n.id_nino;

-- ---------------------------------------------------------------------
-- PRUEBA 3: Procedimiento sin parámetros (estado de morosidad)
-- ---------------------------------------------------------------------
EXEC sp_actualizar_morosos;
SELECT id_nino, nombre, estado FROM nino WHERE estado = 'MOROSO';

-- ---------------------------------------------------------------------
-- PRUEBA 4: Procedimientos con parámetros (casos válidos)
-- ---------------------------------------------------------------------
EXEC sp_registrar_asistencia(1, DATE '2026-12-01', 'S');
-- Vicente paga septiembre
EXEC pkg_jardin.sp_registrar_pago(12, 2026, 9, 170000);
COMMIT;

-- ---------------------------------------------------------------------
-- PRUEBA 5: Excepciones y triggers (cada caso debe mostrar su error)
-- ---------------------------------------------------------------------
DECLARE
  PROCEDURE probar (p_titulo VARCHAR2, p_sql VARCHAR2) IS
  BEGIN
    EXECUTE IMMEDIATE p_sql;
    DBMS_OUTPUT.PUT_LINE('[SIN ERROR] ' || p_titulo);
  EXCEPTION
    WHEN OTHERS THEN
      DBMS_OUTPUT.PUT_LINE('[OK - ERROR CONTROLADO] ' || p_titulo || ' -> ' || SQLERRM);
  END;
BEGIN
  probar('Trigger fila: nivel sin cupos',
         'INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado) ' ||
         'VALUES (''28100099-9'', ''Niño Prueba'', DATE ''2026-05-01'', 1, ''11111111-1'')');
  probar('Trigger fila: pago con monto 0',
         'BEGIN pkg_jardin.sp_registrar_pago(1, 2026, 12, 0); END;');
  probar('Trigger sentencia: eliminar pagos',
         'DELETE FROM pago WHERE id_nino = 1');
  probar('Excepción DUP_VAL_ON_INDEX: mes ya pagado',
         'BEGIN pkg_jardin.sp_registrar_pago(1, 2026, 3, 190000); END;');
  probar('Excepción NO_DATA_FOUND: niño inexistente',
         'BEGIN pkg_jardin.sp_registrar_pago(999, 2026, 11, 190000); END;');
  probar('Excepción de usuario: mes fuera del año parvulario',
         'BEGIN pkg_jardin.sp_registrar_pago(1, 2026, 1, 190000); END;');
  probar('Excepción de usuario: periodo futuro',
         'BEGIN pkg_jardin.sp_generar_resumen(2099, 5); END;');
  probar('Excepción de usuario: asistencia en fin de semana',
         'BEGIN sp_registrar_asistencia(1, DATE ''2026-12-05'', ''S''); END;');
END;
/

-- ---------------------------------------------------------------------
-- PRUEBA 6: Retiro de un niño -> libera cupo y queda auditado
-- ---------------------------------------------------------------------
SELECT id_nivel, nombre, capacidad, cupos_ocupados FROM nivel ORDER BY id_nivel;
UPDATE nino SET estado = 'RETIRADO' WHERE rut = '28100004-4';   -- León deja la sala cuna
COMMIT;
SELECT id_nivel, nombre, capacidad, cupos_ocupados FROM nivel ORDER BY id_nivel;

-- ---------------------------------------------------------------------
-- PRUEBA 7: Tablas de control
-- ---------------------------------------------------------------------
SELECT * FROM error_proceso ORDER BY id_error;
SELECT * FROM auditoria_matricula ORDER BY id_auditoria DESC FETCH FIRST 10 ROWS ONLY;
SELECT * FROM log_operaciones ORDER BY id_log;
