package ar.utn.donatrack.notificaciones.envios.infrastructure.web;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría H-12: un texto largo pasaba la validación y la base lo rechazaba con un 409 "ya está registrado". */
class TopesDeEnvioTest {

    @Test
    void losTextosMasLargosQueSuColumnaSonUn400ConCampo() {
        String largo = "a".repeat(4001);
        var envio = new NotificacionesController.EnvioRequest(largo, "ana@donatrack.org", largo, largo, null, largo, largo);

        var campos = Validation.buildDefaultValidatorFactory().getValidator().validate(envio).stream()
                .map(v -> v.getPropertyPath().toString()).distinct().toList();

        assertThat(campos).containsExactlyInAnyOrder("nombre", "telefono", "whatsapp", "asunto", "mensaje");
    }
}
