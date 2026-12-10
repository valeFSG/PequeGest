package cl.duoc.pequegest.service;

import cl.duoc.pequegest.oracle.JardinOracleRepository;
import cl.duoc.pequegest.oracle.OracleErrorTranslator;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Capa de servicio para la parte relacional. Valida lo básico de la entrada
 * y traduce los errores de Oracle (triggers / RAISE_APPLICATION_ERROR).
 */
@Service
public class JardinService {

    private static final Set<String> ESTADOS = Set.of("ACTIVO", "MOROSO", "RETIRADO");

    private final JardinOracleRepository repo;

    public JardinService(JardinOracleRepository repo) {
        this.repo = repo;
    }

    /** Periodo por defecto: el mes anterior al actual. */
    public static YearMonth periodoPorDefecto() {
        return YearMonth.now().minusMonths(1);
    }

    public Map<String, Object> indicadores() {
        return oracle(repo::indicadores);
    }

    public List<Map<String, Object>> niveles() {
        return oracle(repo::listarNiveles);
    }

    public List<Map<String, Object>> apoderados() {
        return oracle(repo::listarApoderados);
    }

    public List<Map<String, Object>> ninos() {
        return oracle(repo::listarNinos);
    }

    public List<Map<String, Object>> ninos(String texto, Integer idNivel, String estado) {
        return oracle(() -> repo.listarNinos(texto, idNivel, estado));
    }

    public List<Map<String, Object>> ninosPorEstado() {
        return oracle(repo::ninosPorEstado);
    }

    public List<Map<String, Object>> recaudacionMensual() {
        return oracle(repo::recaudacionMensual);
    }

    public List<Map<String, Object>> ultimoResumenNivel() {
        return oracle(repo::ultimoResumenNivel);
    }

    public Map<String, Object> nino(long idNino) {
        return oracle(() -> repo.buscarNino(idNino))
                .orElseThrow(() -> new NegocioException(404, "No existe el niño con id " + idNino + " en Oracle"));
    }

    public void matricular(String rut, String nombre, LocalDate fechaNacimiento, int idNivel, String rutApoderado) {
        if (rut == null || rut.isBlank() || nombre == null || nombre.isBlank() || fechaNacimiento == null) {
            throw new NegocioException(400, "RUT, nombre y fecha de nacimiento son obligatorios");
        }
        oracle(() -> {
            repo.matricular(rut.trim(), nombre.trim(), fechaNacimiento, idNivel, rutApoderado);
            return null;
        });
    }

    public void cambiarEstado(long idNino, String estado) {
        if (!ESTADOS.contains(estado)) {
            throw new NegocioException(400, "Estado no válido: " + estado);
        }
        oracle(() -> {
            repo.cambiarEstado(idNino, estado);
            return null;
        });
    }

    public void cambiarNivel(long idNino, int idNivel) {
        oracle(() -> {
            repo.cambiarNivel(idNino, idNivel);
            return null;
        });
    }

    public void registrarAsistencia(long idNino, LocalDate fecha, String presente) {
        oracle(() -> {
            repo.registrarAsistencia(idNino, fecha, presente);
            return null;
        });
    }

    public List<Map<String, Object>> asistenciaDelMes(int anio, int mes) {
        return oracle(() -> repo.asistenciaDelMes(anio, mes));
    }

    public List<Map<String, Object>> asistenciaDelDia(LocalDate fecha) {
        return oracle(() -> repo.asistenciaDelDia(fecha));
    }

    public void registrarPago(long idNino, int anio, int mes, long monto) {
        oracle(() -> {
            repo.registrarPago(idNino, anio, mes, monto);
            return null;
        });
    }

    public List<Map<String, Object>> ultimosPagos() {
        return oracle(repo::ultimosPagos);
    }

    public List<Map<String, Object>> deudores(int anio, int mes) {
        return oracle(() -> repo.deudores(anio, mes));
    }

    public void generarResumen(int anio, int mes) {
        oracle(() -> {
            repo.generarResumen(anio, mes);
            return null;
        });
    }

    public void actualizarMorosos() {
        oracle(() -> {
            repo.actualizarMorosos();
            return null;
        });
    }

    public List<Map<String, Object>> resumenMensual(int anio, int mes) {
        return oracle(() -> repo.resumenMensual(anio, mes));
    }

    public List<Map<String, Object>> resumenNivel(int anio, int mes) {
        return oracle(() -> repo.resumenNivel(anio, mes));
    }

    public List<Map<String, Object>> errores() {
        return oracle(repo::errores);
    }

    public List<Map<String, Object>> auditoria() {
        return oracle(repo::auditoria);
    }

    public List<Map<String, Object>> logOperaciones() {
        return oracle(repo::logOperaciones);
    }

    private <T> T oracle(Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (DataAccessException ex) {
            throw OracleErrorTranslator.traducir(ex);
        }
    }
}
