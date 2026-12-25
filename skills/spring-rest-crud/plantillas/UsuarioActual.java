package PAQUETE_BASE.shared;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Único lugar que sabe quién es el usuario actual.
 *
 * <p>Provisorio: el header se puede falsificar y no sirve para producción. Al agregar
 * Spring Security se cambia solo esta clase.
 */
@Component
public class UsuarioActual {

    private static final String HEADER = "X-Usuario-Id";

    private final HttpServletRequest request;

    public UsuarioActual(HttpServletRequest request) {
        this.request = request;
    }

    public UUID getId() {
        String valor = request.getHeader(HEADER);
        try {
            return UUID.fromString(valor == null ? "" : valor);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Falta indicar un usuario válido en " + HEADER + ".");
        }
    }
}
