package PAQUETE_BASE.shared.error;

/** El pedido no cumple una regla que no se puede ver mirando solo el request. Responde 422. */
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    /** Campo del request que causó el error, o null si no corresponde a ninguno. */
    public String getCampo() {
        return campo;
    }
}
