package cl.duoc.pequegest.service;

/**
 * Error de negocio que se muestra al usuario. Cuando viene de Oracle, el código
 * corresponde al RAISE_APPLICATION_ERROR del PL/SQL (ej: 20001 = nivel sin cupos).
 */
public class NegocioException extends RuntimeException {

    private final int codigo;

    public NegocioException(int codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public int getCodigo() {
        return codigo;
    }
}
