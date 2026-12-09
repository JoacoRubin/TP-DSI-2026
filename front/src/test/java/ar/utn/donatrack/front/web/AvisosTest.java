package ar.utn.donatrack.front.web;

import ar.utn.donatrack.front.api.ErrorApi;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AvisosTest {

    @Test
    void unErrorDeValidacionViajaConLosCamposParaMarcarlos() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        Avisos.error(ra, new ErrorApi(400, "Revisá los campos marcados", Map.of("telefono", "Es obligatorio")));

        assertThat(ra.getFlashAttributes().get("erroresCampos")).isEqualTo(Map.of("telefono", "Es obligatorio"));
        assertThat(ra.getFlashAttributes().get("aviso")).isEqualTo(
                Map.of("tipo", "error", "mensaje", "Revisá los campos marcados: Teléfono: es obligatorio"));
    }

    @Test
    void unErrorSinCamposSoloMuestraElAviso() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        Avisos.error(ra, new ErrorApi(409, "La entidad ya existe", null));

        assertThat(ra.getFlashAttributes()).doesNotContainKey("erroresCampos");
    }
}
