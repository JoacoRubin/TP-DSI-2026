package ar.utn.donatrack.front.sesion.social;

import ar.utn.donatrack.front.api.Apis;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sin credenciales de Google el login social no existe: ni botón ni endpoint (el sistema anda igual). */
@SpringBootTest
@AutoConfigureMockMvc
class LoginSocialSinConfigurarTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    @Test
    void noHayBotonNiFlujo() throws Exception {
        String html = mvc.perform(get("/login")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).doesNotContain("Ingresar con Google");

        // Sin login social, la ruta no existe: 404 (auditoría B3) y ningún flujo hacia Google.
        var respuesta = mvc.perform(get("/oauth2/authorization/google")).andReturn().getResponse();
        assertThat(respuesta.getStatus()).isEqualTo(404);
        assertThat(respuesta.getRedirectedUrl()).isNull();
    }
}
