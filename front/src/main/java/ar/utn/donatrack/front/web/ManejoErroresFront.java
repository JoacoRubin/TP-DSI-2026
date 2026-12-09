package ar.utn.donatrack.front.web;

import ar.utn.donatrack.front.api.ErrorApi;
import ar.utn.donatrack.front.api.ServicioNoDisponible;
import ar.utn.donatrack.front.sesion.UsuarioSesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Errores de páginas GET: se muestra una página amigable. (Los POST de formularios atrapan
 * {@link ErrorApi} en el controlador para re-renderizar el formulario con los datos cargados.)
 */
@ControllerAdvice
class ManejoErroresFront {

    private static final Logger log = LoggerFactory.getLogger(ManejoErroresFront.class);

    @ModelAttribute("usuario")
    UsuarioSesion usuario() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof UsuarioSesion u ? u : null;
    }

    @ExceptionHandler(ErrorApi.class)
    String errorApi(ErrorApi e, HttpServletRequest req, HttpServletResponse res, Model model) {
        if (e.noAutenticado()) {
            new SecurityContextLogoutHandler().logout(req, res, SecurityContextHolder.getContext().getAuthentication());
            return "redirect:/login?expirada";
        }
        // El texto de la API sirve para las reglas de negocio (422, 403); en un 404 o un 400 trae identificadores y
        // nombres de parámetros que no le dicen nada a la persona, y un 5xx no se explica.
        switch (e.estado()) {
            case 404 -> pagina(res, model, 404, "No encontramos lo que buscabas",
                    "Puede que se haya borrado o que el enlace esté mal.");
            case 400 -> pagina(res, model, 400, "El pedido no es válido",
                    "Alguno de los filtros o datos de la dirección no es válido. Volvé a la página anterior e intentá de nuevo.");
            case 403 -> pagina(res, model, 403, "No tenés acceso a esta página", e.getMessage());
            case 409, 422 -> pagina(res, model, e.estado(), "No se pudo completar", e.getMessage());
            default -> pagina(res, model, 500, "Algo salió mal",
                    "No pudimos procesar tu pedido. Probá nuevamente en unos instantes.");
        }
        return "error";
    }

    private static void pagina(HttpServletResponse res, Model model, int codigo, String titulo, String mensaje) {
        res.setStatus(codigo);
        model.addAttribute("status", codigo);
        model.addAttribute("titulo", titulo);
        model.addAttribute("mensaje", mensaje);
    }

    @ExceptionHandler(ServicioNoDisponible.class)
    String noDisponible(ServicioNoDisponible e, HttpServletResponse res, Model model) {
        log.warn(e.getMessage());
        res.setStatus(503);
        model.addAttribute("titulo", "Servicio no disponible");
        model.addAttribute("mensaje", e.getMessage());
        return "error";
    }
}
