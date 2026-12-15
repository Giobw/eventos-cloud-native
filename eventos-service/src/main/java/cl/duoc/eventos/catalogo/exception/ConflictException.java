package cl.duoc.eventos.catalogo.exception;

/** Regla de negocio que impide la operación (por ejemplo, no quedan entradas suficientes). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
