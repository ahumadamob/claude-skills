package PAQUETE_BASE.shared;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class Paginacion {

    private static final Sort MAS_NUEVO_PRIMERO = Sort.by(Sort.Direction.DESC, "id");

    private Paginacion() {
    }

    /**
     * Deja el listado con un orden completo: el pedido, y a igualdad, lo más nuevo primero.
     * Sin un orden completo, un registro puede repetirse entre páginas o no aparecer.
     */
    public static Pageable ordenar(Pageable pageable) {
        for (Sort.Order orden : pageable.getSort()) {
            if (orden.getProperty().contains(".")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "No se puede ordenar por " + orden.getProperty() + ".");
            }
        }
        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                pageable.getSort().and(MAS_NUEVO_PRIMERO));
    }
}
