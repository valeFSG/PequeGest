package cl.duoc.pequegest.web;

import cl.duoc.pequegest.service.JardinService;
import cl.duoc.pequegest.service.NegocioException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.YearMonth;

/** Pantalla que ejecuta el proceso mensual del package y muestra la información generada. */
@Controller
@RequestMapping("/procesos")
public class ProcesoController {

    private final JardinService jardin;

    public ProcesoController(JardinService jardin) {
        this.jardin = jardin;
    }

    @GetMapping
    public String ver(@RequestParam(required = false) Integer anio,
                      @RequestParam(required = false) Integer mes,
                      Model model) {
        YearMonth p = AsistenciaPagoController.periodo(anio, mes);
        model.addAttribute("activo", "procesos");
        model.addAttribute("anio", p.getYear());
        model.addAttribute("mes", p.getMonthValue());
        model.addAttribute("porNivel", jardin.resumenNivel(p.getYear(), p.getMonthValue()));
        model.addAttribute("detalle", jardin.resumenMensual(p.getYear(), p.getMonthValue()));
        return "procesos";
    }

    @PostMapping("/resumen")
    public String generar(@RequestParam int anio, @RequestParam int mes, RedirectAttributes flash) {
        try {
            jardin.generarResumen(anio, mes);
            flash.addFlashAttribute("ok", "Proceso mensual ejecutado para " + mes + "/" + anio + ".");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/procesos?anio=" + anio + "&mes=" + mes;
    }

    @PostMapping("/morosos")
    public String morosos(@RequestParam int anio, @RequestParam int mes, RedirectAttributes flash) {
        try {
            jardin.actualizarMorosos();
            flash.addFlashAttribute("ok", "Estados de morosidad actualizados. Revisa la pantalla Niños.");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/procesos?anio=" + anio + "&mes=" + mes;
    }
}
