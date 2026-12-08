package ar.utn.donatrack.front.donante;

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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Entrega final: el donante imprime (o guarda en PDF) una constancia de su donación. */
@SpringBootTest
@AutoConfigureMockMvc
class ComprobanteDonacionTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private final ClienteApi donaciones = mock(ClienteApi.class);
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-00000a1b2c3d"); // ids demo: los ceros van adelante
    private static final String HOGAR = "eeeeeeee-0000-0000-0000-000000000001";

    private static Map<String, Object> donacion(String estado, String etiqueta, String entidadId) {
        Map<String, Object> d = new HashMap<>();
        d.put("id", ID.toString());
        d.put("descripcionCorta", "20 unidades de Frazadas");
        d.put("categoria", "Abrigo y descanso");
        d.put("subcategoria", "Frazadas");
        d.put("estado", estado);
        d.put("estadoEtiqueta", etiqueta);
        d.put("registradaEn", "2026-11-10T12:00:00Z");
        d.put("entregadaEn", entidadId == null ? null : "2026-11-13T15:00:00Z");
        d.put("entidadId", entidadId);
        d.put("bienes", List.of(Map.of("descripcion", "Frazadas de abrigo", "cantidad", 20)));
        d.put("historial", List.of(Map.of("hastaEtiqueta", "En depósito", "fecha", "2026-11-10T12:00:00Z")));
        return d;
    }

    @BeforeEach
    void preparar() {
        when(apis.donaciones()).thenReturn(donaciones);
        when(apis.notificaciones()).thenReturn(mock(ClienteApi.class));
        when(donaciones.get(eq("/api/entidades/{id}"), any(Object[].class)))
                .thenReturn(Map.of("razonSocial", "Hogar de Niños Medrano", "direccionFormateada", "Av. Díaz Vélez 4100, CABA"));
    }

    private static UsernamePasswordAuthenticationToken ana() {
        UsuarioSesion u = new UsuarioSesion("u1", "ana@donatrack.org", "Ana Pérez", "DONANTE", "HUMANA",
                "aaaaaaaa-0000-0000-0000-000000000001", "token");
        return new UsernamePasswordAuthenticationToken(u, null, List.of(new SimpleGrantedAuthority("ROLE_DONANTE")));
    }

    private String comprobante() throws Exception {
        return mvc.perform(get("/donante/donaciones/{id}/comprobante", ID).with(authentication(ana())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void laConstanciaDeUnaEntregadaMuestraDonanteBienesYEntidadReceptora() throws Exception {
        when(donaciones.get("/api/donaciones/{id}", ID)).thenReturn(donacion("ENTREGADA", "Entregada", HOGAR));

        String html = comprobante();

        assertThat(html).contains("Constancia de donación", "N.º 0A1B2C3D", "Ana Pérez", "ana@donatrack.org",
                "20 × Frazadas de abrigo", "Hogar de Niños Medrano", "Entregada", "data-imprimir");
    }

    @Test
    void siSigueEnElDepositoLoDiceYNoBuscaEntidad() throws Exception {
        when(donaciones.get("/api/donaciones/{id}", ID)).thenReturn(donacion("EN_DEPOSITO", "En depósito", null));

        String html = comprobante();

        assertThat(html).contains("Constancia de donación", "En depósito", "todavía no fue asignada");
        verify(donaciones, never()).get(eq("/api/entidades/{id}"), any(Object[].class));
    }

    @Test
    void laConstanciaDiceEnQueSedeSeRecibioLaDonacion() throws Exception {
        Map<String, Object> d = donacion("EN_DEPOSITO", "En depósito", null);
        d.put("depositoNombre", "Campus Mozart 2300");
        when(donaciones.get("/api/donaciones/{id}", ID)).thenReturn(d);

        assertThat(comprobante()).contains("recibidos en <strong>Campus Mozart 2300</strong>");
    }
}
