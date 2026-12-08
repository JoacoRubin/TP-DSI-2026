package ar.utn.donatrack.front.sesion;

import ar.utn.donatrack.front.api.Apis;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Pruebas exploratorias: el front no mandaba Content-Security-Policy, así que un XSS que lograra inyectar un
 * {@code <script>} se ejecutaba. Ahora sólo corren los scripts propios, los de Leaflet y los inline que llevan
 * el nonce de ese pedido.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PoliticaDeContenidoTest {

    private static final Pattern NONCE = Pattern.compile("'nonce-([A-Za-z0-9+/=_-]+)'");

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private MockHttpServletResponse pagina() throws Exception {
        return mvc.perform(get("/registro/entidad")).andReturn().getResponse();
    }

    private static String nonce(String politica) {
        Matcher m = NONCE.matcher(politica);
        assertThat(m.find()).as("la política tiene un nonce: %s", politica).isTrue();
        return m.group(1);
    }

    @Test
    void laPoliticaSoloPermiteScriptsPropiosYConNonce() throws Exception {
        String politica = pagina().getHeader("Content-Security-Policy");

        assertThat(politica).isNotNull()
                .contains("default-src 'self'", "object-src 'none'", "frame-ancestors 'none'", "base-uri 'self'",
                        "form-action 'self'", "https://unpkg.com/leaflet@1.9.4/", "https://*.tile.openstreetmap.org");
        String scriptSrc = politica.substring(politica.indexOf("script-src"), politica.indexOf(';', politica.indexOf("script-src")));
        assertThat(scriptSrc).doesNotContain("'unsafe-inline'", "'unsafe-eval'");
    }

    /** La portada inserta Street View de cada sede: sólo se permite enmarcar el embed oficial de Google Maps. */
    @Test
    void soloSePuedenEnmarcarLasVistasOficialesDeGoogleMaps() throws Exception {
        String politica = pagina().getHeader("Content-Security-Policy");

        assertThat(politica).contains("frame-src https://www.google.com/maps/embed;");
        assertThat(politica).contains("frame-ancestors 'none'");
    }

    @Test
    void cadaPedidoTieneSuNonceYTodosLosScriptsDeLaPaginaLoLlevan() throws Exception {
        MockHttpServletResponse r = pagina();
        String nonce = nonce(r.getHeader("Content-Security-Policy"));
        String html = r.getContentAsString();

        assertThat(nonce).isNotEqualTo(nonce(pagina().getHeader("Content-Security-Policy")));
        int scripts = html.split("<script", -1).length - 1;
        int conNonce = html.split("<script[^>]*nonce=\"" + Pattern.quote(nonce) + "\"", -1).length - 1;
        assertThat(scripts).as("la página tiene scripts inline y externos").isGreaterThanOrEqualTo(2);
        assertThat(conNonce).as("scripts con el nonce del pedido").isEqualTo(scripts);
    }
}
