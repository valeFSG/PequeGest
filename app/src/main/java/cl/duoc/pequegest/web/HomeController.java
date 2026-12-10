package cl.duoc.pequegest.web;

import cl.duoc.pequegest.service.JardinService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@Controller
public class HomeController {

    private static final String[] MESES =
            {"", "Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};

    private final JardinService jardin;

    public HomeController(JardinService jardin) {
        this.jardin = jardin;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        List<Map<String, Object>> niveles = jardin.niveles();
        List<Map<String, Object>> estados = jardin.ninosPorEstado();
        List<Map<String, Object>> recaudacion = jardin.recaudacionMensual();
        List<Map<String, Object>> resumen = jardin.ultimoResumenNivel();

        model.addAttribute("activo", "inicio");
        model.addAttribute("ind", jardin.indicadores());
        model.addAttribute("niveles", niveles);
        model.addAttribute("resumen", resumen);

        // Datos ya preparados para Chart.js (listas simples de etiquetas y valores)
        model.addAttribute("nivNombres", columna(niveles, "NOMBRE"));
        model.addAttribute("nivOcupados", columna(niveles, "CUPOS_OCUPADOS"));
        model.addAttribute("nivDisponibles", columna(niveles, "DISPONIBLES"));

        model.addAttribute("estEtiquetas", columna(estados, "ESTADO"));
        model.addAttribute("estTotales", columna(estados, "TOTAL"));

        model.addAttribute("recMeses", recaudacion.stream()
                .map(r -> MESES[((Number) r.get("MES")).intValue()]).toList());
        model.addAttribute("recTotales", columna(recaudacion, "TOTAL"));

        model.addAttribute("asisNiveles", columna(resumen, "NOMBRE_NIVEL"));
        model.addAttribute("asisPct", columna(resumen, "PCT_ASISTENCIA_PROM"));
        model.addAttribute("periodoResumen", resumen.isEmpty() ? null
                : MESES[((Number) resumen.get(0).get("MES")).intValue()] + " " + resumen.get(0).get("ANIO"));
        return "index";
    }

    @GetMapping("/auditoria")
    public String auditoria(Model model) {
        model.addAttribute("activo", "auditoria");
        model.addAttribute("auditoria", jardin.auditoria());
        model.addAttribute("logs", jardin.logOperaciones());
        model.addAttribute("errores", jardin.errores());
        return "auditoria";
    }

    private static List<Object> columna(List<Map<String, Object>> filas, String nombre) {
        return filas.stream().map(f -> f.get(nombre)).toList();
    }
}
