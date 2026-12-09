package ar.utn.donatrack.soporte.web;

import ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException;
import ar.utn.donatrack.contratos.errores.RecursoNoEncontradoException;
import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Traduce excepciones a respuestas RFC 9457 (Problem Details). El dominio nunca conoce HTTP: es este adaptador
 * el que decide el código de estado.
 * <p>
 * Hereda de {@link ResponseEntityExceptionHandler} para que también los errores del framework (JSON mal formado,
 * 415, 405, parte multipart faltante...) salgan como Problem Details en castellano. Antes caían en el formato
 * por defecto de Spring Boot vía {@code /error} y, en los endpoints públicos, en un 401 vacío.
 */
@RestControllerAdvice
public class ManejadorErroresApi extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErroresApi.class);

    @ExceptionHandler(ReglaDeNegocioException.class)
    public ProblemDetail reglaDeNegocio(ReglaDeNegocioException e) {
        return problema(HttpStatus.UNPROCESSABLE_ENTITY, "Regla de negocio violada", e.getMessage());
    }

    /** Más específico que ReglaDeNegocioException: Spring elige este handler para los duplicados. */
    @ExceptionHandler(ar.utn.donatrack.contratos.errores.ConflictoException.class)
    public ProblemDetail conflicto(ar.utn.donatrack.contratos.errores.ConflictoException e) {
        return problema(HttpStatus.CONFLICT, "El dato ya está registrado", e.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ProblemDetail noEncontrado(RecursoNoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", e.getMessage());
    }

    @ExceptionHandler(OperacionNoPermitidaException.class)
    public ProblemDetail noPermitida(OperacionNoPermitidaException e) {
        return problema(HttpStatus.FORBIDDEN, "Operación no permitida", e.getMessage());
    }

    @ExceptionHandler(ar.utn.donatrack.contratos.errores.ServicioNoDisponibleException.class)
    public ProblemDetail servicioNoDisponible(ar.utn.donatrack.contratos.errores.ServicioNoDisponibleException e) {
        log.warn("Servicio no disponible: {}", e.getCause() == null ? e.getMessage() : e.getCause().getMessage());
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Servicio no disponible", e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail argumentoInvalido(IllegalArgumentException e) {
        return problema(HttpStatus.BAD_REQUEST, "Datos inválidos", e.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers,
                                                                  HttpStatusCode estado, WebRequest pedido) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> errores.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return conErrores(errores);
    }

    /** Validación de parámetros y de elementos de listas ({@code List<@NotNull @Valid X>}): dice cuál falló. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
                                                                            HttpHeaders headers, HttpStatusCode estado,
                                                                            WebRequest pedido) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getParameterValidationResults().forEach(r -> {
            String nombre = r.getMethodParameter().getParameterName();
            String clave = (nombre == null ? "valor" : nombre) + (r.getContainerIndex() != null ? "[" + r.getContainerIndex() + "]" : "");
            errores.putIfAbsent(clave, r.getResolvableErrors().stream().map(m -> m.getDefaultMessage())
                    .collect(Collectors.joining("; ")));
        });
        return conErrores(errores);
    }

    /** Cuerpo ilegible: si Jackson sabe en qué campo falló (enum o número inválido), se dice cuál. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e, HttpHeaders headers,
                                                                  HttpStatusCode estado, WebRequest pedido) {
        // Una regla que valida en el constructor (records de valor) llega envuelta por Jackson: sigue siendo un 422.
        Throwable causa = e.getMostSpecificCause();
        if (causa instanceof ReglaDeNegocioException regla) {
            return ResponseEntity.unprocessableEntity().body(reglaDeNegocio(regla));
        }
        if (e.getCause() instanceof JsonMappingException m && !m.getPath().isEmpty()) {
            String campo = m.getPath().stream()
                    .map(r -> r.getFieldName() != null ? r.getFieldName() : "[" + r.getIndex() + "]")
                    .collect(Collectors.joining(".")).replace(".[", "[");
            String mensaje = "Valor inválido";
            if (m instanceof InvalidFormatException f && f.getTargetType() != null && f.getTargetType().isEnum()) {
                mensaje = "Valor inválido; los posibles son: " + java.util.Arrays.stream(f.getTargetType().getEnumConstants())
                        .map(String::valueOf).collect(Collectors.joining(", "));
            }
            ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "Datos inválidos", "El campo '" + campo + "' tiene un valor inválido");
            p.setProperty("errores", Map.of(campo, mensaje));
            return ResponseEntity.badRequest().body(p);
        }
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Pedido inválido",
                "El cuerpo del pedido no es un JSON válido o falta."));
    }

    /** Un endpoint multipart llamado con otro tipo de contenido (si no declara consumes). */
    @ExceptionHandler(MultipartException.class)
    public ProblemDetail noEsMultipart(MultipartException e) {
        if (e instanceof MaxUploadSizeExceededException) {
            return problema(HttpStatus.PAYLOAD_TOO_LARGE, "Archivo demasiado grande", "El archivo supera el tamaño máximo permitido.");
        }
        return problema(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado",
                "Este endpoint espera multipart/form-data.");
    }

    /**
     * Red de seguridad: un error no previsto es un 500 en Problem Details, sin su mensaje (puede tener detalles
     * internos), que va al log. Los errores de seguridad siguen su camino: los resuelve Spring Security (401/403).
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail inesperado(Exception e) throws Exception {
        if (e instanceof AccessDeniedException || e instanceof AuthenticationException) {
            throw e;
        }
        log.error("Error no previsto", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                "Ocurrió un error inesperado. Quedó registrado; probá de nuevo en unos minutos.");
    }

    /** Títulos y detalles en castellano para los errores del framework, que Spring arma en inglés. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object cuerpo, HttpHeaders headers,
                                                             HttpStatusCode estado, WebRequest pedido) {
        if (cuerpo == null && e instanceof org.springframework.web.ErrorResponse respuesta) {
            cuerpo = respuesta.getBody(); // Spring lo completa después; lo tomamos acá para traducirlo
        }
        if (cuerpo instanceof ProblemDetail p) {
            String[] texto = enCastellano(e);
            if (texto != null) {
                p.setTitle(texto[0]);
                p.setDetail(texto[1]);
            }
        }
        return super.handleExceptionInternal(e, cuerpo, headers, estado, pedido);
    }

    private static String[] enCastellano(Exception e) {
        return switch (e) {
            case HttpMediaTypeNotSupportedException m -> new String[]{"Tipo de contenido no soportado",
                    "Este endpoint espera " + m.getSupportedMediaTypes().stream().map(Object::toString)
                            .collect(Collectors.joining(" o ")) + "."};
            case HttpRequestMethodNotSupportedException m -> new String[]{"Método no permitido",
                    "Este recurso no acepta " + m.getMethod() + "."};
            case HttpMediaTypeNotAcceptableException m -> new String[]{"Formato no disponible",
                    "No podemos responder en el formato pedido."};
            case MissingServletRequestPartException m -> new String[]{"Pedido inválido",
                    "Falta la parte '" + m.getRequestPartName() + "' del formulario."};
            case MissingServletRequestParameterException m -> new String[]{"Pedido inválido",
                    "Falta el parámetro '" + m.getParameterName() + "'."};
            case NoResourceFoundException m -> new String[]{"No encontrado", "No existe ese recurso."};
            case MaxUploadSizeExceededException m -> new String[]{"Archivo demasiado grande",
                    "El archivo supera el tamaño máximo permitido."};
            default -> null;
        };
    }

    private ResponseEntity<Object> conErrores(Map<String, String> errores) {
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "Datos inválidos", "Revisá los campos marcados");
        p.setProperty("errores", errores);
        return ResponseEntity.badRequest().body(p);
    }

    /**
     * Red de seguridad: un dato que la base rechaza (texto más largo que su columna, valor único repetido
     * por una carrera) es un error del pedido, no un 500. El detalle técnico va al log, nunca a la respuesta.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail datoRechazadoPorLaBase(DataIntegrityViolationException e) {
        log.warn("Dato rechazado por la base: {}", e.getMostSpecificCause().getMessage());
        return problema(HttpStatus.CONFLICT, "No se pudo guardar",
                "Algún dato es demasiado largo o ya está registrado. Revisá los datos e intentá de nuevo.");
    }

    @ExceptionHandler(DateTimeParseException.class)
    public ProblemDetail fechaInvalida(DateTimeParseException e) {
        return problema(HttpStatus.BAD_REQUEST, "Fecha inválida",
                "'" + e.getParsedString() + "' no es una fecha o período válido (formatos: AAAA-MM-DD o AAAA-MM)");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail parametroInvalido(MethodArgumentTypeMismatchException e) {
        return problema(HttpStatus.BAD_REQUEST, "Parámetro inválido",
                "El parámetro '" + e.getName() + "' tiene un valor inválido: " + e.getValue());
    }

    private ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
        log.debug("{}: {}", titulo, detalle);
        ProblemDetail p = ProblemDetail.forStatusAndDetail(estado, detalle);
        p.setTitle(titulo);
        return p;
    }
}
