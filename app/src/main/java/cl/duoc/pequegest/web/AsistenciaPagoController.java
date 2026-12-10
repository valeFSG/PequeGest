package cl.duoc.pequegest.web;

import cl.duoc.pequegest.service.JardinService;
import cl.duoc.pequegest.service.NegocioException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.YearMonth;

@Controller
public class AsistenciaPagoController {

    private final JardinService jardin;

    public AsistenciaPagoController(JardinService jardin) {
        this.jardin = jardin;
    }

    // ------------------------------------------------------------ asistencia
    @GetMapping("/asistencia")
    public String asistencia(@RequestParam(required = false) Integer anio,
                             @RequestParam(required = false) Integer mes,
                             Model model) {
        YearMonth p = periodo(anio, mes);
        model.addAttribute("activo", "asistencia");
        model.addAttribute("anio", p.getYear());
        model.addAttribute("mes", p.getMonthValue());
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("ninos", jardin.ninos());
        model.addAttribute("filas", jardin.asistenciaDelMes(p.getYear(), p.getMonthValue()));
        return "asistencia";
    }

    @PostMapping("/asistencia")
    public String registrarAsistencia(@RequestParam long idNino,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                      @RequestParam String presente,
                                      RedirectAttributes flash) {
        try {
            jardin.registrarAsistencia(idNino, fecha, presente);
            flash.addFlashAttribute("ok", "Asistencia registrada.");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/asistencia?anio=" + fecha.getYear() + "&mes=" + fecha.getMonthValue();
    }

    // ------------------------------------------------------------ pagos
    @GetMapping("/pagos")
    public String pagos(@RequestParam(required = false) Integer anio,
                        @RequestParam(required = false) Integer mes,
                        Model model) {
        YearMonth p = periodo(anio, mes);
        model.addAttribute("activo", "pagos");
        model.addAttribute("anio", p.getYear());
        model.addAttribute("mes", p.getMonthValue());
        model.addAttribute("ninos", jardin.ninos());
        model.addAttribute("deudores", jardin.deudores(p.getYear(), p.getMonthValue()));
        model.addAttribute("pagos", jardin.ultimosPagos());
        return "pagos";
    }

    @PostMapping("/pagos")
    public String registrarPago(@RequestParam long idNino,
                                @RequestParam int anio,
                                @RequestParam int mes,
                                @RequestParam long monto,
                                RedirectAttributes flash) {
        try {
            jardin.registrarPago(idNino, anio, mes, monto);
            flash.addFlashAttribute("ok", "Pago registrado.");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/pagos";
    }

    static YearMonth periodo(Integer anio, Integer mes) {
        YearMonth def = JardinService.periodoPorDefecto();
        return YearMonth.of(anio == null ? def.getYear() : anio, mes == null ? def.getMonthValue() : mes);
    }
}
