package ar.utn.donatrack.front.web;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.api.ClienteApi;
import ar.utn.donatrack.front.api.ErrorApi;
import ar.utn.donatrack.front.sesion.UsuarioSesion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Auditoría M8: un 404 decía "probá nuevamente en unos instantes", un filtro inválido era un 500 que mostraba el
 * nombre del parámetro y un recurso inexistente mostraba "no encontrado/a" con el UUID.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PaginasDeErrorTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private final ClienteApi donaciones = mock(ClienteApi.class);

    @BeforeEach
    void preparar() {
        when(apis.donaciones()).thenReturn(donaciones);
        when(apis.logistica()).thenReturn(mock(ClienteApi.class));
    }

    private static UsernamePasswordAuthenticationToken admin() {
        UsuarioSesion u = new UsuarioSesion("u1", "admin@donatrack.org", "Admin", "ADMIN", null, "ref", "token");
        return new UsernamePasswordAuthenticationToken(u, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private String pagina(String ruta, int esperado) throws Exception {
        return mvc.perform(get(ruta).with(authentication(admin())))
                .andExpect(status().is(esperado)).andReturn().getResponse().getContentAsString();
    }

    @Test
    void unaPaginaQueNoExisteLoDiceSinSugerirQueEsAlgoTemporal() throws Exception {
        // MockMvc no hace el forward a /error del contenedor: se simula como lo hace Tomcat ante una URL inexistente.
        String html = mvc.perform(get("/error").with(authentication(admin())).accept(org.springframework.http.MediaType.TEXT_HTML)
                        .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, 404)
                        .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_REQUEST_URI, "/no-existe"))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();

        assertThat(html).contains("No encontramos esta página").doesNotContain("Probá nuevamente");
    }

    @Test
    void unFiltroInvalidoEsUn400SinNombresInternos() throws Exception {
        when(donaciones.get(anyString(), any(Object[].class)))
                .thenThrow(new ErrorApi(400, "El parámetro 'estado' tiene un valor inválido: XYZ", Map.of()));

        assertThat(pagina("/admin/donaciones?estado=XYZ", 400)).contains("no es válido").doesNotContain("parámetro 'estado'");
    }

    @Test
    void unRecursoInexistenteNoMuestraElIdentificador() throws Exception {
        String id = "00000000-0000-0000-0000-00000000dead";
        when(donaciones.get(anyString(), any(Object[].class)))
                .thenThrow(new ErrorApi(404, "Donación no encontrado/a: " + id, Map.of()));

        assertThat(pagina("/admin/asignaciones/" + id, 404)).contains("No encontramos")
                .doesNotContain(id).doesNotContain("encontrado/a");
    }
}
