package ar.utn.donatrack.front.sesion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.List;

/**
 * Sin sesión, una ruta protegida manda al login; pero una ruta que NO EXISTE es un 404. Antes, un enlace roto
 * terminaba en "Ingresar" sin ninguna explicación (Spring Security decide antes de saber si hay controlador).
 */
class EntradaSinSesion implements AuthenticationEntryPoint {

    private final AuthenticationEntryPoint login = new LoginUrlAuthenticationEntryPoint("/login");
    private final List<HandlerMapping> mapeos;

    EntradaSinSesion(List<HandlerMapping> mapeos) {
        this.mapeos = mapeos;
    }

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res, AuthenticationException e)
            throws IOException, jakarta.servlet.ServletException {
        if (existe(req)) {
            login.commence(req, res, e);
        } else {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private boolean existe(HttpServletRequest req) {
        for (HandlerMapping m : mapeos) {
            // El que sirve archivos estáticos acepta cualquier ruta: no dice si la página existe.
            if (m instanceof org.springframework.web.servlet.handler.SimpleUrlHandlerMapping) {
                continue;
            }
            try {
                if (m.getHandler(req) != null) {
                    return true;
                }
            } catch (Exception ex) {
                return true; // p. ej. método no soportado: la ruta existe
            }
        }
        return false;
    }
}
