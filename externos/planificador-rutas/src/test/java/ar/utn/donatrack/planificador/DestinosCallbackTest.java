package ar.utn.donatrack.planificador;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Auditoría M-03: el planificador hacía POST a cualquier callbackUrl (probado contra otro servicio interno): un
 * SSRF sin autenticación si se despliega. Sólo acepta los orígenes configurados.
 */
class DestinosCallbackTest {

    private final DestinosCallback destinos = new DestinosCallback(List.of("http://localhost:8082", "http://logistica:8082"));

    @Test
    void aceptaElCallbackDeLogistica() {
        assertThatCode(() -> destinos.exigirPermitido("http://localhost:8082/api/planificaciones/callback")).doesNotThrowAnyException();
        assertThatCode(() -> destinos.exigirPermitido("http://logistica:8082/api/planificaciones/callback")).doesNotThrowAnyException();
    }

    @Test
    void rechazaOtrosOrigenesAunqueEmpiecenIgual() {
        assertThatThrownBy(() -> destinos.exigirPermitido("http://localhost:8083/api/qa-ssrf-probe"))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("callbackUrl");
        assertThatThrownBy(() -> destinos.exigirPermitido("http://localhost:8082.otro.com/cb"))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> destinos.exigirPermitido("no es una url"))
                .isInstanceOf(ResponseStatusException.class);
    }
}
