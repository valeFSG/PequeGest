package cl.duoc.pequegest.web;

import cl.duoc.pequegest.mongo.FichaForm;
import cl.duoc.pequegest.service.FichaService;
import cl.duoc.pequegest.service.NegocioException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** CRUD de fichas (MongoDB) desde el frontend. */
@Controller
@RequestMapping("/fichas")
public class FichaController {

    private final FichaService fichas;

    public FichaController(FichaService fichas) {
        this.fichas = fichas;
    }

    // READ - listado y búsqueda por alergia
    @GetMapping
    public String listar(@RequestParam(required = false) String alergia, Model model) {
        model.addAttribute("activo", "fichas");
        model.addAttribute("alergia", alergia);
        model.addAttribute("fichas", fichas.listar(alergia));
        return "fichas";
    }

    // READ - detalle
    @GetMapping("/{idNino}")
    public String detalle(@PathVariable long idNino, Model model) {
        model.addAttribute("activo", "fichas");
        model.addAttribute("ficha", fichas.obtener(idNino));
        model.addAttribute("tipos", FichaService.TIPOS_OBSERVACION);
        return "ficha-detalle";
    }

    // CREATE - formulario
    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("activo", "fichas");
        model.addAttribute("form", new FichaForm());
        model.addAttribute("ninos", fichas.ninosSinFicha());
        model.addAttribute("editando", false);
        return "ficha-form";
    }

    // CREATE
    @PostMapping
    public String crear(@ModelAttribute("form") FichaForm form, RedirectAttributes flash) {
        try {
            fichas.crear(form);
            flash.addFlashAttribute("ok", "Ficha creada.");
            return "redirect:/fichas/" + form.getIdNino();
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            return "redirect:/fichas/nueva";
        }
    }

    // UPDATE - formulario
    @GetMapping("/{idNino}/editar")
    public String editar(@PathVariable long idNino, Model model) {
        model.addAttribute("activo", "fichas");
        model.addAttribute("form", FichaForm.desde(fichas.obtener(idNino)));
        model.addAttribute("editando", true);
        return "ficha-form";
    }

    // UPDATE
    @PostMapping("/{idNino}")
    public String actualizar(@PathVariable long idNino, @ModelAttribute("form") FichaForm form,
                             RedirectAttributes flash) {
        try {
            fichas.actualizar(idNino, form);
            flash.addFlashAttribute("ok", "Ficha actualizada.");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/fichas/" + idNino;
    }

    // UPDATE parcial ($push)
    @PostMapping("/{idNino}/observaciones")
    public String observacion(@PathVariable long idNino,
                              @RequestParam String educadora,
                              @RequestParam String tipo,
                              @RequestParam String texto,
                              RedirectAttributes flash) {
        try {
            fichas.agregarObservacion(idNino, educadora, tipo, texto);
            flash.addFlashAttribute("ok", "Observación agregada.");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/fichas/" + idNino;
    }

    // DELETE
    @PostMapping("/{idNino}/eliminar")
    public String eliminar(@PathVariable long idNino, RedirectAttributes flash) {
        try {
            fichas.eliminar(idNino);
            flash.addFlashAttribute("ok", "Ficha del niño " + idNino + " eliminada.");
        } catch (NegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/fichas";
    }
}
