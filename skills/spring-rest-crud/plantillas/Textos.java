package PAQUETE_BASE.shared;

public final class Textos {

    private Textos() {
    }

    /** Saca los espacios de las puntas. Un texto vacío se convierte en null. */
    public static String limpiar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.strip();
    }
}
