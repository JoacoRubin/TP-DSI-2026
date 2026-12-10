package ar.utn.donatrack.front.comun;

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

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El aviso en vivo de notificaciones: además de cuántas hay sin leer, el front necesita la última no leída
 * para mostrar su asunto en el momento (antes había que recargar la página para enterarse).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AvisoDeNotificacionesTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private final ClienteApi notificaciones = mock(ClienteApi.class);

    @BeforeEach
    void preparar() {
        when(apis.notificaciones()).thenReturn(notificaciones);
    }

    private static UsernamePasswordAuthenticationToken ana() {
        UsuarioSesion u = new UsuarioSesion("d1", "ana@x.org", "Ana", "DONANTE", null, null, "token");
        return new UsernamePasswordAuthenticationToken(u, null, List.of(new SimpleGrantedAuthority("ROLE_DONANTE")));
    }

    private static Map<String, Object> notificacion(String id, String asunto, String creadaEn, boolean leida) {
        return Map.of("id", id, "asunto", asunto, "mensaje", "Detalle de " + asunto, "creadaEn", creadaEn, "leida", leida);
    }

    @Test
    void devuelveLaCantidadYLaUltimaNoLeidaPorFecha() throws Exception {
        when(notificaciones.lista(eq("/api/notificaciones/mias"))).thenReturn(List.of(
                notificacion("a", "Tu donación fue asignada", "2026-12-09T10:00:00Z", false),
                notificacion("b", "Tu donación está en camino", "2026-12-09T12:00:00Z", false),
                notificacion("c", "Ya leída y más nueva", "2026-12-09T13:00:00Z", true)));

        mvc.perform(get("/front-api/notificaciones/no-leidas").with(authentication(ana())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(2))
                .andExpect(jsonPath("$.ultima.id").value("b"))
                .andExpect(jsonPath("$.ultima.asunto").value("Tu donación está en camino"))
                .andExpect(jsonPath("$.ultima.creadaEn").value("2026-12-09T12:00:00Z"));
    }

    @Test
    void sinNoLeidasNoHayUltima() throws Exception {
        when(notificaciones.lista(eq("/api/notificaciones/mias"))).thenReturn(List.of(
                notificacion("c", "Ya leída", "2026-12-09T13:00:00Z", true)));

        mvc.perform(get("/front-api/notificaciones/no-leidas").with(authentication(ana())))
                .andExpect(jsonPath("$.cantidad").value(0))
                .andExpect(jsonPath("$.ultima").doesNotExist());
    }

    @Test
    void siElServicioNoRespondeElAvisoNoRompeLaPagina() throws Exception {
        when(notificaciones.lista(eq("/api/notificaciones/mias"))).thenThrow(new IllegalStateException("caído"));

        mvc.perform(get("/front-api/notificaciones/no-leidas").with(authentication(ana())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(0));
    }
}
