package ar.utn.donatrack.front.web;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.api.ClienteApi;
import ar.utn.donatrack.front.api.ServicioNoDisponible;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Auditoría H7: con un servicio caído, el inicio de cada rol era una página 503 entera. Ahora cada inicio
 * degrada por bloque, como el panel de administración: carga, avisa qué no está disponible y muestra el resto.
 */
@SpringBootTest
@AutoConfigureMockMvc
class InicioPorBloquesTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private final ClienteApi caido = mock(ClienteApi.class);
    private final ServicioNoDisponible falla = new ServicioNoDisponible("donaciones", new RuntimeException("caído"));

    @BeforeEach
    void preparar() {
        when(caido.get(anyString())).thenThrow(falla);
        when(caido.get(anyString(), any(Object[].class))).thenThrow(falla);
        when(caido.lista(anyString())).thenThrow(falla);
        when(caido.lista(anyString(), any(Object[].class))).thenThrow(falla);
        when(apis.donaciones()).thenReturn(caido);
        when(apis.logistica()).thenReturn(caido);
        when(apis.incentivos()).thenReturn(caido);
        when(apis.notificaciones()).thenReturn(caido);
    }

    private static UsernamePasswordAuthenticationToken como(String rol) {
        UsuarioSesion u = new UsuarioSesion("u1", "x@donatrack.org", "Ana", rol, null,
                "11111111-1111-1111-1111-111111111111", "token");
        return new UsernamePasswordAuthenticationToken(u, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }

    private String inicio(String ruta, String rol) throws Exception {
        return mvc.perform(get(ruta).with(authentication(como(rol))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void elInicioDelDonanteCargaConElAviso() throws Exception {
        assertThat(inicio("/donante", "DONANTE")).contains("Hola,", "no está disponible");
    }

    @Test
    void elInicioDeLaEntidadCargaConElAviso() throws Exception {
        assertThat(inicio("/entidad", "BENEFICIARIA")).contains("Publicar una necesidad", "no está disponible")
                .doesNotContain("Todavía no hay entregas");
    }

    @Test
    void lasRutasDelChoferCarganConElAvisoSinDecirQueNoTieneRutas() throws Exception {
        assertThat(inicio("/chofer", "CHOFER")).contains("Mis rutas", "no está disponible")
                .doesNotContain("No tenés rutas asignadas");
    }

    @Test
    void elPanelDeAdministracionCargaAunqueDonacionesEsteCaido() throws Exception {
        assertThat(inicio("/admin", "ADMIN")).contains("Panel de administración", "no está disponible");
    }
}
