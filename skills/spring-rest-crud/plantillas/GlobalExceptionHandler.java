package PAQUETE_BASE.shared.error;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;

/**
 * Convierte las excepciones en respuestas. Si el error corresponde a campos del request, van en
 * {@code errors}: el nombre del campo y la lista de sus mensajes.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String DATOS_INVALIDOS = "Hay datos inválidos.";

    @ExceptionHandler
    public ProblemDetail noEncontrado(NoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, e.getMessage(), Map.of());
    }

    @ExceptionHandler
    public ProblemDetail conflicto(ConflictoException e) {
        return problema(HttpStatus.CONFLICT, e.getMessage(), porCampo(e.getCampo(), e.getMessage()));
    }

    @ExceptionHandler
    public ProblemDetail reglaNegocio(ReglaNegocioException e) {
        return problema(
                HttpStatus.UNPROCESSABLE_CONTENT,
                e.getMessage(),
                porCampo(e.getCampo(), e.getMessage()));
    }

    /** Red de seguridad: por ejemplo, dos altas simultáneas con el mismo código. */
    @ExceptionHandler
    public ProblemDetail integridad(DataIntegrityViolationException e) {
        LOG.warn("La base rechazó los datos", e);
        return problema(
                HttpStatus.CONFLICT, "Los datos chocan con otros que ya están guardados.", Map.of());
    }

    /** El listado se pidió ordenado por un atributo que no existe. */
    @ExceptionHandler
    public ProblemDetail ordenInvalido(PropertyReferenceException e) {
        return problema(
                HttpStatus.BAD_REQUEST, "No se puede ordenar por " + e.getPropertyName() + ".", Map.of());
    }

    @ExceptionHandler
    public ProblemDetail inesperado(Exception e) {
        LOG.error("Error inesperado", e);
        return problema(
                HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado.", Map.of());
    }

    /** Validaciones del request: se informan todas juntas. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        Map<String, List<String>> errors = e.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.groupingBy(
                        FieldError::getField,
                        TreeMap::new,
                        Collectors.mapping(FieldError::getDefaultMessage, Collectors.toList())));
        return ResponseEntity.badRequest()
                .body(problema(HttpStatus.BAD_REQUEST, DATOS_INVALIDOS, errors));
    }

    /** El JSON no se pudo leer. Ocurre antes de validar, por ejemplo con "fecha": "hola". */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String campo = e.getCause() instanceof DatabindException causa ? campo(causa) : "";
        ProblemDetail problema = campo.isEmpty()
                ? problema(HttpStatus.BAD_REQUEST, "No se pudo leer el pedido.", Map.of())
                : problema(
                        HttpStatus.BAD_REQUEST,
                        DATOS_INVALIDOS,
                        porCampo(campo, "Tiene un valor o formato inválido."));
        return ResponseEntity.badRequest().body(problema);
    }

    private static String campo(DatabindException causa) {
        return causa.getPath().stream()
                .map(JacksonException.Reference::getPropertyName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("."));
    }

    private static Map<String, List<String>> porCampo(String campo, String mensaje) {
        return campo == null ? Map.of() : Map.of(campo, List.of(mensaje));
    }

    private static ProblemDetail problema(
            HttpStatus status, String detalle, Map<String, List<String>> errors) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalle);
        if (!errors.isEmpty()) {
            problema.setProperty("errors", errors);
        }
        return problema;
    }
}
