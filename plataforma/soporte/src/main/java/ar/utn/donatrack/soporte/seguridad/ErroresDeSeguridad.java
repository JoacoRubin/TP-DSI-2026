package ar.utn.donatrack.soporte.seguridad;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.net.URI;

/**
 * Los 401 y 403 que corta la cadena de seguridad, antes del controlador, salían sin cuerpo (auditoría H-10).
 * Acá se escriben como Problem Details, igual que el resto de los errores, sin perder el encabezado
 * WWW-Authenticate del estándar Bearer.
 */
public final class ErroresDeSeguridad {

    private static final ObjectMapper JSON = new ObjectMapper().addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class);

    public static final AuthenticationEntryPoint NO_AUTENTICADO = (pedido, respuesta, e) -> {
        new BearerTokenAuthenticationEntryPoint().commence(pedido, respuesta, e);
        escribir(pedido, respuesta, HttpStatus.UNAUTHORIZED, "No autenticado",
                "Falta el token de acceso o no es válido. Iniciá sesión de nuevo.");
    };

    public static final AccessDeniedHandler SIN_PERMISO = (pedido, respuesta, e) -> {
        new BearerTokenAccessDeniedHandler().handle(pedido, respuesta, e);
        escribir(pedido, respuesta, HttpStatus.FORBIDDEN, "Sin permiso", "Tu usuario no tiene permiso para esta operación.");
    };

    private ErroresDeSeguridad() {
    }

    private static void escribir(HttpServletRequest pedido, HttpServletResponse respuesta, HttpStatus estado, String titulo,
                                 String detalle) throws IOException {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(estado, detalle);
        p.setTitle(titulo);
        p.setInstance(URI.create(pedido.getRequestURI()));
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        JSON.writeValue(respuesta.getOutputStream(), p);
    }
}
