package cl.duoc.eventos.bff.exception;

/** Un microservicio interno respondió con error (4xx/5xx): el BFF devuelve el mismo estado y cuerpo. */
public class DownstreamException extends RuntimeException {

    private final int status;
    private final String body;

    public DownstreamException(int status, String body) {
        super("El servicio interno respondió " + status);
        this.status = status;
        this.body = body;
    }

    public int status() {
        return status;
    }

    public String body() {
        return body;
    }
}
