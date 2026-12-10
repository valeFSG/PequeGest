-- =====================================================================
-- PequeGest - Script 05: Datos de prueba (ejecutar DESPUÉS de los triggers,
-- así los cupos de cada nivel se calculan solos)
-- Datos ficticios. Periodo con movimientos: marzo a noviembre 2026.
-- =====================================================================

INSERT INTO nivel VALUES (1, 'Sala Cuna Menor',  3, 12, 4, 0, 190000);
INSERT INTO nivel VALUES (2, 'Sala Cuna Mayor', 12, 24, 6, 0, 190000);
INSERT INTO nivel VALUES (3, 'Medio Menor',     24, 36, 8, 0, 170000);
INSERT INTO nivel VALUES (4, 'Medio Mayor',     36, 48, 8, 0, 170000);

INSERT INTO apoderado VALUES ('11111111-1', 'Carolina Muñoz Soto',      '+56911111111', 'carolina.munoz@mail.cl');
INSERT INTO apoderado VALUES ('12222222-2', 'Pedro Vargas Oyarzún',     '+56922222222', 'pedro.vargas@mail.cl');
INSERT INTO apoderado VALUES ('13333333-3', 'Daniela Barría Cárcamo',   '+56933333333', 'daniela.barria@mail.cl');
INSERT INTO apoderado VALUES ('14444444-4', 'Jorge Mansilla Ruiz',      '+56944444444', 'jorge.mansilla@mail.cl');
INSERT INTO apoderado VALUES ('15555555-5', 'Francisca Low Andrade',    '+56955555555', 'francisca.low@mail.cl');
INSERT INTO apoderado VALUES ('16666666-6', 'Camila Uribe Navarro',     '+56966666666', 'camila.uribe@mail.cl');
INSERT INTO apoderado VALUES ('17777777-7', 'Rodrigo Alvarado Paredes', '+56977777777', 'rodrigo.alvarado@mail.cl');
INSERT INTO apoderado VALUES ('18888888-8', 'Javiera Gallardo Vera',    '+56988888888', 'javiera.gallardo@mail.cl');
INSERT INTO apoderado VALUES ('19999999-9', 'Nicolás Haro Bórquez',     '+56999999999', 'nicolas.haro@mail.cl');
INSERT INTO apoderado VALUES ('20111111-K', 'Valeria Ojeda Pérez',      '+56910101010', 'valeria.ojeda@mail.cl');
INSERT INTO apoderado VALUES ('20222222-1', 'Sebastián Cárdenas Toro',  '+56920202020', 'sebastian.cardenas@mail.cl');
INSERT INTO apoderado VALUES ('20333333-2', 'Paula Montiel Saldivia',   '+56930303030', 'paula.montiel@mail.cl');
INSERT INTO apoderado VALUES ('20444444-3', 'Ignacio Bahamonde Silva',  '+56940404040', 'ignacio.bahamonde@mail.cl');
INSERT INTO apoderado VALUES ('20555555-4', 'Antonia Teuber Díaz',      '+56950505050', 'antonia.teuber@mail.cl');

-- Niños (el id se genera solo: 1..20 en este orden)
-- Nivel 1: Sala Cuna Menor (queda LLENO: 4/4)
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('28100001-1', 'Emilia Muñoz',     DATE '2025-12-10', 1, '11111111-1', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('28100002-2', 'Gaspar Vargas',    DATE '2025-11-22', 1, '12222222-2', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('28100003-3', 'Isidora Barría',   DATE '2026-01-15', 1, '13333333-3', DATE '2026-04-01');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('28100004-4', 'León Mansilla',    DATE '2026-04-03', 1, '14444444-4', DATE '2026-08-03');
-- Nivel 2: Sala Cuna Mayor
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27900005-5', 'Florencia Low',    DATE '2025-01-20', 2, '15555555-5', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27900006-6', 'Agustín Uribe',    DATE '2025-03-11', 2, '16666666-6', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27900007-7', 'Julieta Alvarado', DATE '2025-02-28', 2, '17777777-7', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27900008-8', 'Benjamín Gallardo',DATE '2025-05-05', 2, '18888888-8', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27900009-9', 'Amanda Haro',      DATE '2025-04-17', 2, '19999999-9', DATE '2026-03-02');
-- Nivel 3: Medio Menor
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27500010-1', 'Bastián Ojeda',    DATE '2024-02-09', 3, '20111111-K', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27500011-2', 'Matilde Cárdenas', DATE '2024-04-30', 3, '20222222-1', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27500012-3', 'Vicente Montiel',  DATE '2024-01-12', 3, '20333333-2', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27500013-4', 'Josefa Bahamonde', DATE '2024-06-21', 3, '20444444-3', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27500014-5', 'Maximiliano Teuber',DATE '2024-03-03', 3, '20555555-4', DATE '2026-03-02');
-- Nivel 4: Medio Mayor
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27100015-6', 'Martina Muñoz',    DATE '2023-01-25', 4, '11111111-1', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27100016-7', 'Lucas Vargas',     DATE '2023-03-14', 4, '12222222-2', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27100017-8', 'Sofía Mansilla',   DATE '2023-05-08', 4, '14444444-4', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27100018-9', 'Mateo Gallardo',   DATE '2023-02-02', 4, '18888888-8', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27100019-K', 'Renata Haro',      DATE '2023-07-19', 4, '19999999-9', DATE '2026-03-02');
INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado, fecha_matricula) VALUES ('27100020-1', 'Joaquín Ojeda',    DATE '2023-04-11', 4, '20111111-K', DATE '2026-03-02');

-- ---------------------------------------------------------------------
-- Asistencia octubre y noviembre 2026 (un solo INSERT masivo: el trigger
-- de sentencia deja UN registro en LOG_OPERACIONES)
-- Casos especiales:
--   Florencia Low (27900005-5) y Lucas Vargas (27100016-7): asistencia baja
--   Renata Haro (27100019-K): sin registros en noviembre
-- ---------------------------------------------------------------------
INSERT INTO asistencia (id_nino, fecha, presente)
SELECT n.id_nino,
       d.fecha,
       CASE
         WHEN n.rut IN ('27900005-5', '27100016-7') AND MOD(TO_NUMBER(TO_CHAR(d.fecha, 'DD')), 2) = 0 THEN 'N'
         WHEN MOD(TO_NUMBER(TO_CHAR(d.fecha, 'DD')) + n.id_nino, 9) = 0 THEN 'N'
         ELSE 'S'
       END
  FROM nino n
 CROSS JOIN (SELECT DATE '2026-10-01' + LEVEL - 1 AS fecha
               FROM dual CONNECT BY LEVEL <= 61) d
 WHERE TO_CHAR(d.fecha, 'DY', 'NLS_DATE_LANGUAGE=ENGLISH') NOT IN ('SAT', 'SUN')
   AND d.fecha >= n.fecha_matricula
   AND NOT (n.rut = '27100019-K' AND d.fecha >= DATE '2026-11-01');

-- ---------------------------------------------------------------------
-- Pagos de marzo a noviembre 2026 (un solo INSERT masivo)
-- Casos especiales:
--   Julieta Alvarado (27900007-7): no paga desde julio  -> MOROSA
--   Vicente Montiel (27500012-3): no paga desde septiembre -> deuda de 2 meses
-- ---------------------------------------------------------------------
INSERT INTO pago (id_nino, anio, mes, monto, fecha_pago)
SELECT n.id_nino,
       2026,
       m.mes,
       nv.valor_mensualidad,
       TO_DATE('2026' || LPAD(m.mes, 2, '0') || '05', 'YYYYMMDD')
  FROM nino n
  JOIN nivel nv ON nv.id_nivel = n.id_nivel
 CROSS JOIN (SELECT LEVEL + 2 AS mes FROM dual CONNECT BY LEVEL <= 9) m
 WHERE m.mes >= EXTRACT(MONTH FROM n.fecha_matricula)
   AND NOT (n.rut = '27900007-7' AND m.mes >= 7)
   AND NOT (n.rut = '27500012-3' AND m.mes >= 9);

COMMIT;

-- Verificación rápida
SELECT id_nivel, nombre, capacidad, cupos_ocupados FROM nivel ORDER BY id_nivel;
