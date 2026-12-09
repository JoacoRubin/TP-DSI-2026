package ar.utn.donatrack.notificaciones.envios.infrastructure.web;

import ar.utn.donatrack.contratos.notificaciones.MedioNotificacion;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auditoría B-19: pedir SMS sin teléfono caía a email sin avisar, y "abc" como teléfono quedaba ENVIADA por SMS.
 */
class TelefonoSegunMedioTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    private List<String> errores(String telefono, String whatsapp, MedioNotificacion medio) {
        var envio = new NotificacionesController.EnvioRequest("Ana", "ana@donatrack.org", telefono, whatsapp, medio,
                "Hola", "Mensaje");
        return validador.validate(envio).stream().map(v -> v.getPropertyPath().toString()).toList();
    }

    @Test
    void unTelefonoQueNoEsUnNumeroSeRechaza() {
        assertThat(errores("abc", null, null)).containsExactly("telefono");
        assertThat(errores(null, "abc", null)).containsExactly("whatsapp");
    }

    @Test
    void pedirSmsOWhatsappSinElNumeroSeRechazaEnLugarDeCaerAEmail() {
        assertThat(errores(null, null, MedioNotificacion.SMS)).containsExactly("numeroParaElMedio");
        assertThat(errores("+54 11 4300-1200", null, MedioNotificacion.WHATSAPP)).containsExactly("numeroParaElMedio");
    }

    @Test
    void unNumeroValidoConSuMedioPasa() {
        assertThat(errores("+54 11 4300-1200", null, MedioNotificacion.SMS)).isEmpty();
        assertThat(errores(null, "+54 9 11 5123-4567", MedioNotificacion.WHATSAPP)).isEmpty();
        assertThat(errores(null, null, null)).isEmpty();
    }
}
