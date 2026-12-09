package ar.utn.donatrack.incentivos.infrastructure.web;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría B-05: PATCH .../preferencias con {} ocultaba las insignias (el boolean primitivo valía false). */
class PreferenciasRequestTest {

    @Test
    void sinIndicarLaVisibilidadElPedidoNoEsValido() {
        var vacio = new IncentivosController.PreferenciasRequest(null);

        assertThat(Validation.buildDefaultValidatorFactory().getValidator().validate(vacio))
                .extracting(v -> v.getPropertyPath().toString()).containsExactly("insigniasVisibles");
    }
}
