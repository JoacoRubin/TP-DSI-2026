package ar.utn.donatrack.planificador;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Orígenes (esquema, host y puerto) a los que el planificador acepta responder. Sin esta lista, cualquiera podía
 * hacerle pegar a una URL arbitraria (SSRF). Se compara el origen y no un prefijo de texto: con prefijo,
 * "http://localhost:8082.otro.com" pasaría.
 */
@Component
class DestinosCallback {

    private final Set<String> permitidos;

    DestinosCallback(@Value("${planificador.callback.origenes-permitidos:http://localhost:8082}") List<String> origenes) {
        this.permitidos = origenes.stream().map(DestinosCallback::origen).collect(Collectors.toUnmodifiableSet());
    }

    void exigirPermitido(String callbackUrl) {
        String origen;
        try {
            origen = origen(callbackUrl);
        } catch (RuntimeException e) {
            origen = null;
        }
        if (origen == null || !permitidos.contains(origen)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "callbackUrl no está entre los destinos permitidos");
        }
    }

    private static String origen(String url) {
        URI u = URI.create(url.trim());
        if (u.getScheme() == null || u.getHost() == null) {
            throw new IllegalArgumentException("URL sin esquema u host: " + url);
        }
        int puerto = u.getPort() != -1 ? u.getPort() : "https".equalsIgnoreCase(u.getScheme()) ? 443 : 80;
        return u.getScheme().toLowerCase(Locale.ROOT) + "://" + u.getHost().toLowerCase(Locale.ROOT) + ":" + puerto;
    }
}
