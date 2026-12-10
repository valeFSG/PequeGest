package cl.duoc.pequegest.api;

import cl.duoc.pequegest.service.JardinService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * API REST (backend) sobre Oracle. Demuestra que los programas PL/SQL se pueden
 * reutilizar desde cualquier otra aplicación (web, móvil, Postman, etc.).
 */
@RestController
@RequestMapping("/api")
public class JardinApiController {

    private final JardinService jardin;

    public JardinApiController(JardinService jardin) {
        this.jardin = jardin;
    }

    @GetMapping("/niveles")
    public List<Map<String, Object>> niveles() {
        return jardin.niveles();
    }

    @GetMapping("/ninos")
    public List<Map<String, Object>> ninos() {
        return jardin.ninos();
    }

    public record AsistenciaRequest(long idNino, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                    String presente) {
    }

    @PostMapping("/asistencia")
    public Map<String, String> asistencia(@RequestBody AsistenciaRequest req) {
        jardin.registrarAsistencia(req.idNino(), req.fecha(), req.presente());
        return Map.of("resultado", "Asistencia registrada");
    }

    public record PagoRequest(long idNino, int anio, int mes, long monto) {
    }

    @PostMapping("/pagos")
    public Map<String, String> pago(@RequestBody PagoRequest req) {
        jardin.registrarPago(req.idNino(), req.anio(), req.mes(), req.monto());
        return Map.of("resultado", "Pago registrado");
    }

    @PostMapping("/procesos/resumen")
    public Map<String, Object> generarResumen(@RequestParam int anio, @RequestParam int mes) {
        jardin.generarResumen(anio, mes);
        return Map.of("resultado", "Proceso ejecutado", "porNivel", jardin.resumenNivel(anio, mes));
    }

    @GetMapping("/resumen")
    public List<Map<String, Object>> resumen(@RequestParam int anio, @RequestParam int mes) {
        return jardin.resumenMensual(anio, mes);
    }

    @GetMapping("/resumen/niveles")
    public List<Map<String, Object>> resumenNiveles(@RequestParam int anio, @RequestParam int mes) {
        return jardin.resumenNivel(anio, mes);
    }
}
