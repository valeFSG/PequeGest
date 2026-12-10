package cl.duoc.pequegest.api;

import cl.duoc.pequegest.service.NegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/** Devuelve los errores de negocio (incluidos los de Oracle) como JSON. */
@RestControllerAdvice(basePackages = "cl.duoc.pequegest.api")
public class ApiErrorHandler {

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<Map<String, Object>> negocio(NegocioException ex) {
        HttpStatus status = switch (ex.getCodigo()) {
            case 404 -> HttpStatus.NOT_FOUND;
            case 409 -> HttpStatus.CONFLICT;
            case 500 -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.BAD_REQUEST;   // incluye ORA-200xx de los triggers / procedimientos
        };
        return ResponseEntity.status(status).body(Map.of("codigo", ex.getCodigo(), "mensaje", ex.getMessage()));
    }
}
