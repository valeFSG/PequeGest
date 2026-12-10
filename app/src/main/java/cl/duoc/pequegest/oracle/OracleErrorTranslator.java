package cl.duoc.pequegest.oracle;

import cl.duoc.pequegest.service.NegocioException;
import org.springframework.dao.DataAccessException;

import java.sql.SQLException;

/**
 * Convierte los errores de Oracle (ORA-20001: mensaje...) en NegocioException,
 * para mostrar en pantalla el mensaje definido en los triggers y procedimientos.
 */
public final class OracleErrorTranslator {

    private OracleErrorTranslator() {
    }

    public static NegocioException traducir(DataAccessException ex) {
        Throwable causa = ex.getMostSpecificCause();
        int codigo = 0;
        if (causa instanceof SQLException sql) {
            codigo = sql.getErrorCode();
        }
        String mensaje = causa.getMessage() == null ? ex.getMessage() : causa.getMessage();
        // Solo la primera línea (Oracle agrega el stack ORA-06512 en las siguientes)
        mensaje = mensaje.split("\\R")[0];
        // Quita el prefijo "ORA-20001: "
        mensaje = mensaje.replaceFirst("^ORA-\\d{5}:\\s*", "");
        return new NegocioException(codigo, mensaje);
    }
}
