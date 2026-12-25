package PAQUETE_BASE.shared.error;

/** El pedido choca con lo que ya está guardado: duplicado o registro en uso. Responde 409. */
public class ConflictoException extends RuntimeException {

    private final String campo;

    public ConflictoException(String mensaje) {
        this(null, mensaje);
    }

    public ConflictoException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    /** Campo del request que causó el error, o null si no corresponde a ninguno. */
    public String getCampo() {
        return campo;
    }
}
