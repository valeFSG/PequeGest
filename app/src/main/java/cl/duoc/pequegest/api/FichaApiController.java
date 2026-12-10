package cl.duoc.pequegest.api;

import cl.duoc.pequegest.mongo.FichaForm;
import cl.duoc.pequegest.mongo.FichaNino;
import cl.duoc.pequegest.service.FichaService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** API REST con el CRUD completo de fichas en MongoDB. */
@RestController
@RequestMapping("/api/fichas")
public class FichaApiController {

    private final FichaService fichas;

    public FichaApiController(FichaService fichas) {
        this.fichas = fichas;
    }

    @GetMapping
    public List<FichaNino> listar(@RequestParam(required = false) String alergia) {
        return fichas.listar(alergia);
    }

    @GetMapping("/{idNino}")
    public FichaNino obtener(@PathVariable long idNino) {
        return fichas.obtener(idNino);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FichaNino crear(@RequestBody FichaForm form) {
        return fichas.crear(form);
    }

    @PutMapping("/{idNino}")
    public FichaNino actualizar(@PathVariable long idNino, @RequestBody FichaForm form) {
        return fichas.actualizar(idNino, form);
    }

    public record ObservacionRequest(String educadora, String tipo, String texto) {
    }

    @PostMapping("/{idNino}/observaciones")
    public FichaNino observacion(@PathVariable long idNino, @RequestBody ObservacionRequest req) {
        fichas.agregarObservacion(idNino, req.educadora(), req.tipo(), req.texto());
        return fichas.obtener(idNino);
    }

    @DeleteMapping("/{idNino}")
    public Map<String, String> eliminar(@PathVariable long idNino) {
        fichas.eliminar(idNino);
        return Map.of("resultado", "Ficha eliminada");
    }
}
