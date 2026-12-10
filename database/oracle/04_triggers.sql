-- =====================================================================
-- PequeGest - Script 04: Triggers
--   Nivel de FILA:      trg_nino_valida_cupo, trg_nino_cupos_auditoria, trg_pago_valida
--   Nivel de SENTENCIA: trg_pago_no_eliminar, trg_asistencia_log, trg_pago_log
-- =====================================================================

-- ---------------------------------------------------------------------
-- FILA - BEFORE: impide matricular (o cambiar de nivel / reincorporar)
-- a un niño en un nivel sin cupos. Consulta NIVEL (otra tabla), así se
-- evita el error de tabla mutante (ORA-04091).
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_nino_valida_cupo
BEFORE INSERT OR UPDATE OF id_nivel, estado ON nino
FOR EACH ROW
DECLARE
  v_capacidad   nivel.capacidad%TYPE;
  v_ocupados    nivel.cupos_ocupados%TYPE;
  v_nombre      nivel.nombre%TYPE;
  v_ya_ocupaba  BOOLEAN := FALSE;
BEGIN
  IF :NEW.estado = 'RETIRADO' THEN
    RETURN;   -- un niño retirado no ocupa cupo
  END IF;

  IF UPDATING THEN
    v_ya_ocupaba := (:OLD.estado <> 'RETIRADO' AND :OLD.id_nivel = :NEW.id_nivel);
  END IF;

  IF NOT v_ya_ocupaba THEN
    SELECT capacidad, cupos_ocupados, nombre
      INTO v_capacidad, v_ocupados, v_nombre
      FROM nivel
     WHERE id_nivel = :NEW.id_nivel;

    IF v_ocupados >= v_capacidad THEN
      RAISE_APPLICATION_ERROR(-20001, 'El nivel ' || v_nombre || ' no tiene cupos disponibles ('
                                       || v_ocupados || '/' || v_capacidad || ')');
    END IF;
  END IF;

  IF INSERTING AND :NEW.fecha_matricula IS NULL THEN
    :NEW.fecha_matricula := TRUNC(SYSDATE);
  END IF;
END;
/

-- ---------------------------------------------------------------------
-- FILA - AFTER: mantiene NIVEL.CUPOS_OCUPADOS y deja auditoría de cada
-- matrícula, cambio de nivel/estado o eliminación.
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_nino_cupos_auditoria
AFTER INSERT OR UPDATE OR DELETE ON nino
FOR EACH ROW
DECLARE
  v_operacion VARCHAR2(10);
BEGIN
  -- Libera el cupo anterior
  IF (UPDATING OR DELETING) AND :OLD.estado <> 'RETIRADO' THEN
    UPDATE nivel SET cupos_ocupados = cupos_ocupados - 1 WHERE id_nivel = :OLD.id_nivel;
  END IF;

  -- Ocupa el cupo nuevo
  IF (INSERTING OR UPDATING) AND :NEW.estado <> 'RETIRADO' THEN
    UPDATE nivel SET cupos_ocupados = cupos_ocupados + 1 WHERE id_nivel = :NEW.id_nivel;
  END IF;

  v_operacion := CASE WHEN INSERTING THEN 'INSERT' WHEN UPDATING THEN 'UPDATE' ELSE 'DELETE' END;

  INSERT INTO auditoria_matricula (operacion, id_nino, nombre_nino, nivel_anterior, nivel_nuevo,
                                   estado_anterior, estado_nuevo)
  VALUES (v_operacion, NVL(:NEW.id_nino, :OLD.id_nino), NVL(:NEW.nombre, :OLD.nombre),
          :OLD.id_nivel, :NEW.id_nivel, :OLD.estado, :NEW.estado);
END;
/

-- ---------------------------------------------------------------------
-- FILA - BEFORE: valida cada pago antes de grabarlo
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_pago_valida
BEFORE INSERT OR UPDATE ON pago
FOR EACH ROW
BEGIN
  IF :NEW.monto IS NULL OR :NEW.monto <= 0 THEN
    RAISE_APPLICATION_ERROR(-20030, 'El monto del pago debe ser mayor a cero');
  END IF;

  IF :NEW.fecha_pago IS NULL THEN
    :NEW.fecha_pago := SYSDATE;
  END IF;
END;
/

-- ---------------------------------------------------------------------
-- SENTENCIA - BEFORE: los pagos nunca se eliminan (control de la
-- sentencia DELETE completa, sin importar cuántas filas afecte)
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_pago_no_eliminar
BEFORE DELETE ON pago
BEGIN
  RAISE_APPLICATION_ERROR(-20031, 'Los pagos no se pueden eliminar: son respaldo contable');
END;
/

-- ---------------------------------------------------------------------
-- SENTENCIA - AFTER: bitácora de cambios en ASISTENCIA y PAGO.
-- Se dispara UNA vez por sentencia (un INSERT masivo = un registro).
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER trg_asistencia_log
AFTER INSERT OR UPDATE OR DELETE ON asistencia
DECLARE
  v_operacion VARCHAR2(10);
BEGIN
  -- INSERTING/UPDATING son predicados PL/SQL: se evalúan fuera de la sentencia SQL
  v_operacion := CASE WHEN INSERTING THEN 'INSERT' WHEN UPDATING THEN 'UPDATE' ELSE 'DELETE' END;
  INSERT INTO log_operaciones (tabla, operacion) VALUES ('ASISTENCIA', v_operacion);
END;
/

CREATE OR REPLACE TRIGGER trg_pago_log
AFTER INSERT OR UPDATE ON pago
DECLARE
  v_operacion VARCHAR2(10);
BEGIN
  v_operacion := CASE WHEN INSERTING THEN 'INSERT' ELSE 'UPDATE' END;
  INSERT INTO log_operaciones (tabla, operacion) VALUES ('PAGO', v_operacion);
END;
/
