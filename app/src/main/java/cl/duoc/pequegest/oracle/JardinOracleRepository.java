package cl.duoc.pequegest.oracle;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Acceso a Oracle. La lógica de negocio vive en la base de datos (PL/SQL):
 * aquí solo se llaman los procedimientos, funciones y package, y se consultan
 * las tablas que ellos generan.
 */
@Repository
public class JardinOracleRepository {

    private final JdbcTemplate jdbc;

    public JardinOracleRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ consultas base

    public Map<String, Object> indicadores() {
        return jdbc.queryForMap("""
                SELECT fn_total_ninos_activos AS total_activos,
                       (SELECT COUNT(*) FROM nino WHERE estado = 'MOROSO') AS morosos,
                       (SELECT SUM(capacidad) - SUM(cupos_ocupados) FROM nivel) AS cupos_libres,
                       (SELECT COUNT(*) FROM error_proceso) AS errores,
                       (SELECT NVL(SUM(monto), 0) FROM pago WHERE anio = (SELECT MAX(anio) FROM pago)) AS recaudado_anio,
                       (SELECT MAX(anio) FROM pago) AS anio_pagos
                  FROM dual
                """);
    }

    public List<Map<String, Object>> listarNiveles() {
        return jdbc.queryForList("""
                SELECT id_nivel, nombre, edad_min_meses, edad_max_meses, capacidad, cupos_ocupados,
                       capacidad - cupos_ocupados AS disponibles, valor_mensualidad
                  FROM nivel
                 ORDER BY id_nivel
                """);
    }

    public List<Map<String, Object>> listarApoderados() {
        return jdbc.queryForList("SELECT rut, nombre FROM apoderado ORDER BY nombre");
    }

    public List<Map<String, Object>> listarNinos() {
        return listarNinos(null, null, null);
    }

    /**
     * Listado con buscador y filtros. Solo se agregan al WHERE las condiciones
     * que vienen informadas, siempre con parámetros (?) para evitar SQL injection.
     */
    public List<Map<String, Object>> listarNinos(String texto, Integer idNivel, String estado) {
        StringBuilder sql = new StringBuilder("""
                SELECT n.id_nino, n.rut, n.nombre, fn_edad_meses(n.fecha_nacimiento) AS edad_meses,
                       nv.id_nivel, nv.nombre AS nivel, a.nombre AS apoderado, n.estado, n.fecha_matricula
                  FROM nino n
                  JOIN nivel nv ON nv.id_nivel = n.id_nivel
                  JOIN apoderado a ON a.rut = n.rut_apoderado
                 WHERE 1 = 1
                """);
        List<Object> params = new ArrayList<>();
        if (texto != null && !texto.isBlank()) {
            sql.append(" AND (UPPER(n.nombre) LIKE ? OR n.rut LIKE ? OR UPPER(a.nombre) LIKE ?)");
            String patron = "%" + texto.trim().toUpperCase() + "%";
            params.add(patron);
            params.add("%" + texto.trim() + "%");
            params.add(patron);
        }
        if (idNivel != null) {
            sql.append(" AND n.id_nivel = ?");
            params.add(idNivel);
        }
        if (estado != null && !estado.isBlank()) {
            sql.append(" AND n.estado = ?");
            params.add(estado);
        }
        sql.append(" ORDER BY n.id_nino");
        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    // ------------------------------------------------------------------ datos para gráficos

    public List<Map<String, Object>> ninosPorEstado() {
        return jdbc.queryForList("""
                SELECT estado, COUNT(*) AS total
                  FROM nino
                 GROUP BY estado
                 ORDER BY estado
                """);
    }

    /** Recaudación por mes del último año con pagos. */
    public List<Map<String, Object>> recaudacionMensual() {
        return jdbc.queryForList("""
                SELECT anio, mes, SUM(monto) AS total
                  FROM pago
                 WHERE anio = (SELECT MAX(anio) FROM pago)
                 GROUP BY anio, mes
                 ORDER BY mes
                """);
    }

    /** Consolidado por nivel del último periodo procesado por PKG_JARDIN. */
    public List<Map<String, Object>> ultimoResumenNivel() {
        return jdbc.queryForList("""
                SELECT anio, mes, nombre_nivel, total_ninos, pct_asistencia_prom, ninos_morosos, total_facturado
                  FROM resumen_nivel
                 WHERE anio * 100 + mes = (SELECT MAX(anio * 100 + mes) FROM resumen_nivel)
                 ORDER BY id_nivel
                """);
    }

    public Optional<Map<String, Object>> buscarNino(long idNino) {
        List<Map<String, Object>> filas = jdbc.queryForList("""
                SELECT n.id_nino, n.nombre, nv.nombre AS nivel, n.estado
                  FROM nino n JOIN nivel nv ON nv.id_nivel = n.id_nivel
                 WHERE n.id_nino = ?
                """, idNino);
        return filas.stream().findFirst();
    }

    // ------------------------------------------------------------------ matrícula (activa triggers)

    /** INSERT directo: el trigger TRG_NINO_VALIDA_CUPO rechaza si el nivel está lleno. */
    public void matricular(String rut, String nombre, LocalDate fechaNacimiento, int idNivel, String rutApoderado) {
        jdbc.update("""
                INSERT INTO nino (rut, nombre, fecha_nacimiento, id_nivel, rut_apoderado)
                VALUES (?, ?, ?, ?, ?)
                """, rut, nombre, Date.valueOf(fechaNacimiento), idNivel, rutApoderado);
    }

    public void cambiarEstado(long idNino, String estado) {
        jdbc.update("UPDATE nino SET estado = ? WHERE id_nino = ?", estado, idNino);
    }

    public void cambiarNivel(long idNino, int idNivel) {
        jdbc.update("UPDATE nino SET id_nivel = ? WHERE id_nino = ?", idNivel, idNino);
    }

    // ------------------------------------------------------------------ asistencia

    public void registrarAsistencia(long idNino, LocalDate fecha, String presente) {
        jdbc.update("BEGIN sp_registrar_asistencia(?, ?, ?); END;", idNino, Date.valueOf(fecha), presente);
    }

    /** Usa las funciones del package dentro de una sentencia SQL. */
    public List<Map<String, Object>> asistenciaDelMes(int anio, int mes) {
        return jdbc.queryForList("""
                SELECT n.id_nino, n.nombre, nv.nombre AS nivel,
                       pkg_jardin.fn_dias_asistidos(n.id_nino, ?, ?) AS dias_asistidos,
                       pkg_jardin.fn_dias_habiles(?, ?)              AS dias_habiles,
                       pkg_jardin.fn_pct_asistencia(n.id_nino, ?, ?) AS pct_asistencia
                  FROM nino n JOIN nivel nv ON nv.id_nivel = n.id_nivel
                 WHERE n.estado <> 'RETIRADO'
                 ORDER BY nv.id_nivel, n.nombre
                """, anio, mes, anio, mes, anio, mes);
    }

    /** Estado de cada niño en un día: S (presente), N (ausente) o null (sin registro). */
    public List<Map<String, Object>> asistenciaDelDia(LocalDate fecha) {
        return jdbc.queryForList("""
                SELECT n.id_nino, n.nombre, nv.nombre AS nivel, a.presente
                  FROM nino n
                  JOIN nivel nv ON nv.id_nivel = n.id_nivel
                  LEFT JOIN asistencia a ON a.id_nino = n.id_nino AND a.fecha = ?
                 WHERE n.estado <> 'RETIRADO'
                 ORDER BY nv.id_nivel, n.nombre
                """, Date.valueOf(fecha));
    }

    // ------------------------------------------------------------------ pagos

    public void registrarPago(long idNino, int anio, int mes, long monto) {
        jdbc.update("BEGIN pkg_jardin.sp_registrar_pago(?, ?, ?, ?); END;", idNino, anio, mes, monto);
    }

    public List<Map<String, Object>> ultimosPagos() {
        return jdbc.queryForList("""
                SELECT p.id_pago, n.nombre, p.anio, p.mes, p.monto, p.fecha_pago
                  FROM pago p JOIN nino n ON n.id_nino = p.id_nino
                 ORDER BY p.fecha_pago DESC, p.id_pago DESC
                 FETCH FIRST 25 ROWS ONLY
                """);
    }

    public List<Map<String, Object>> deudores(int anio, int mes) {
        return jdbc.queryForList("""
                SELECT * FROM (
                  SELECT n.id_nino, n.nombre, nv.nombre AS nivel, n.estado,
                         pkg_jardin.fn_meses_adeudados(n.id_nino, ?, ?) AS meses_adeudados
                    FROM nino n JOIN nivel nv ON nv.id_nivel = n.id_nivel
                   WHERE n.estado <> 'RETIRADO')
                 WHERE meses_adeudados > 0
                 ORDER BY meses_adeudados DESC
                """, anio, mes);
    }

    // ------------------------------------------------------------------ procesos PL/SQL

    public void generarResumen(int anio, int mes) {
        jdbc.update("BEGIN pkg_jardin.sp_generar_resumen(?, ?); END;", anio, mes);
    }

    public void actualizarMorosos() {
        jdbc.update("BEGIN sp_actualizar_morosos; END;");
    }

    public List<Map<String, Object>> resumenMensual(int anio, int mes) {
        return jdbc.queryForList("""
                SELECT * FROM resumen_mensual
                 WHERE anio = ? AND mes = ?
                 ORDER BY nombre_nivel, id_nino
                """, anio, mes);
    }

    public List<Map<String, Object>> resumenNivel(int anio, int mes) {
        return jdbc.queryForList("""
                SELECT * FROM resumen_nivel
                 WHERE anio = ? AND mes = ?
                 ORDER BY id_nivel
                """, anio, mes);
    }

    // ------------------------------------------------------------------ control

    public List<Map<String, Object>> errores() {
        return jdbc.queryForList("SELECT * FROM error_proceso ORDER BY id_error DESC FETCH FIRST 30 ROWS ONLY");
    }

    public List<Map<String, Object>> auditoria() {
        return jdbc.queryForList("SELECT * FROM auditoria_matricula ORDER BY id_auditoria DESC FETCH FIRST 40 ROWS ONLY");
    }

    public List<Map<String, Object>> logOperaciones() {
        return jdbc.queryForList("SELECT * FROM log_operaciones ORDER BY id_log DESC FETCH FIRST 40 ROWS ONLY");
    }
}
