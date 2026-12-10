package cl.duoc.pequegest.web;

import cl.duoc.pequegest.service.JardinService;
import cl.duoc.pequegest.service.NegocioException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/ninos")
public class NinoController {

    private final JardinService jardin;

    public NinoController(JardinService jardin) {
        this.jardin = jardin;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Integer nivel,
                         @RequestParam(required = false) String estado,
                         Model model) {
        model.addAttribute("activo", "ninos");
        model.addAttribute("q", q);
        model.addAttribute("fNivel", nivel);
        model.addAttribute("fEstado", estado);
        model.addAttribute("estados", java.util.List.of("ACTIVO", "MOROSO", "RETIRADO"));
        model.addAttribute("filtrando", (q != null && !q.isBlank()) || nivel != null
                || (estado != null && !estado.isBlank()));
        model.addAttribute("ninos", jardin.ninos(q, nivel, estado));
        model.addAttribute("niveles", jardin.niveles());
        model.addAttribute("apoderados", jardin.apoderados());
        return "ninos";
    }

    @PostMapping
    public String matricular(@RequestParam String rut,
                             @RequestParam String nombre,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaNacimiento,
                             @RequestParam int idNivel,
                             @RequestParam String rutApoderado,
                             RedirectAttributes flash) {
        try {
            jardin.matricular(rut, nombre, fechaNacimiento, idNivel, rutApoderado);
            flash.addFlashAttribute("ok", nombre + " fue matriculado(a).");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/ninos";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable long id, @RequestParam String estado, RedirectAttributes flash) {
        try {
            jardin.cambiarEstado(id, estado);
            flash.addFlashAttribute("ok", "Estado del niño " + id + " cambiado a " + estado + ".");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/ninos";
    }

    @PostMapping("/{id}/nivel")
    public String cambiarNivel(@PathVariable long id, @RequestParam int idNivel, RedirectAttributes flash) {
        try {
            jardin.cambiarNivel(id, idNivel);
            flash.addFlashAttribute("ok", "Niño " + id + " cambiado de nivel.");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/ninos";
    }
}
