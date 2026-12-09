package ar.utn.donatrack.front.admin;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.api.ClienteApi;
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

/** Auditoría B4: una búsqueda sin resultados dejaba una raya o una tabla vacía con encabezados, sin mensaje. */
@SpringBootTest
@AutoConfigureMockMvc
class TablasVaciasTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    @BeforeEach
    void preparar() {
        ClienteApi donaciones = mock(ClienteApi.class);
        when(apis.donaciones()).thenReturn(donaciones);
        when(donaciones.lista(anyString(), any(Object[].class))).thenReturn(List.of());
        when(donaciones.get(anyString(), any(Object[].class)))
                .thenReturn(Map.of("elementos", List.of(), "total", 0, "pagina", 0, "totalPaginas", 0));
    }

    private String pagina(String ruta) throws Exception {
        UsuarioSesion u = new UsuarioSesion("u1", "admin@donatrack.org", "Admin", "ADMIN", null, "ref", "token");
        return mvc.perform(get(ruta).with(authentication(new UsernamePasswordAuthenticationToken(u, null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void entidadesSinResultadosLoDiceYNoMuestraLaTabla() throws Exception {
        assertThat(pagina("/admin/entidades?texto=zzzz")).contains("No encontramos entidades").doesNotContain("<table");
    }

    @Test
    void donantesSinResultadosLoDiceYNoMuestraLaTabla() throws Exception {
        assertThat(pagina("/admin/donantes?texto=zzzz")).contains("No encontramos donantes").doesNotContain("<table");
    }
}
