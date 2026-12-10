package cl.duoc.pequegest.web;

import cl.duoc.pequegest.service.NegocioException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/** Si una página no puede cargar (ej: Oracle apagado), muestra el error en pantalla. */
@ControllerAdvice(basePackages = "cl.duoc.pequegest.web")
public class WebErrorHandler {

    @ExceptionHandler(NegocioException.class)
    public String negocio(NegocioException ex, Model model) {
        model.addAttribute("activo", "");
        model.addAttribute("mensaje", ex.getMessage());
        model.addAttribute("codigo", ex.getCodigo());
        return "error";
    }
}
