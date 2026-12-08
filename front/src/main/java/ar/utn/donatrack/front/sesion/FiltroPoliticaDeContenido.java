package ar.utn.donatrack.front.sesion;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Content-Security-Policy con un nonce por pedido. Sólo se ejecutan los scripts propios, los de Leaflet y los
 * inline que llevan {@code th:attr="nonce=${cspNonce}"}: un {@code <script>} inyectado por un XSS no tiene el
 * nonce y el navegador lo bloquea.
 * <p>
 * Concesión consciente: los estilos admiten {@code 'unsafe-inline'} porque las plantillas usan atributos
 * {@code style}. Un estilo inyectado puede desfigurar la página, pero no ejecutar código.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FiltroPoliticaDeContenido extends OncePerRequestFilter {

    /** Nombre del atributo del pedido que leen las plantillas. */
    public static final String ATRIBUTO_NONCE = "cspNonce";

    private static final String LEAFLET = "https://unpkg.com/leaflet@1.9.4/";
    private static final String TILES = "https://*.tile.openstreetmap.org";
    private static final String STREET_VIEW = "https://www.google.com/maps/embed";

    private final SecureRandom azar = new SecureRandom();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        byte[] bytes = new byte[16];
        azar.nextBytes(bytes);
        String nonce = Base64.getEncoder().encodeToString(bytes);
        request.setAttribute(ATRIBUTO_NONCE, nonce);
        response.setHeader("Content-Security-Policy", String.join("; ",
                "default-src 'self'",
                "script-src 'self' 'nonce-" + nonce + "' " + LEAFLET,
                "style-src 'self' 'unsafe-inline' " + LEAFLET,
                "img-src 'self' data: blob: " + LEAFLET + " " + TILES,
                "connect-src 'self'",
                // Street View de las sedes en la portada: sólo el embed oficial de Google Maps.
                "frame-src " + STREET_VIEW,
                "font-src 'self'",
                "object-src 'none'",
                "base-uri 'self'",
                "form-action 'self'",
                "frame-ancestors 'none'"));
        chain.doFilter(request, response);
    }
}
