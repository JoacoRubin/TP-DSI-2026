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

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Paneles de donante y entidad: muestran dónde va cada donación en el recorrido Donante → Depósito → Camión → Entidad. */
@SpringBootTest
@AutoConfigureMockMvc
class PanelesConRecorridoTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private final ClienteApi donaciones = mock(ClienteApi.class);
    private final ClienteApi logistica = mock(ClienteApi.class);
    private final ClienteApi incentivos = mock(ClienteApi.class);

    @BeforeEach
    void preparar() {
        when(apis.donaciones()).thenReturn(donaciones);
        when(apis.logistica()).thenReturn(logistica);
        when(apis.incentivos()).thenReturn(incentivos);
        when(apis.notificaciones()).thenReturn(mock(ClienteApi.class));
        when(donaciones.lista(anyString())).thenReturn(List.of());
    }

    private static UsernamePasswordAuthenticationToken como(String rol, String perfil, String referencia) {
        UsuarioSesion u = new UsuarioSesion("u1", "x@donatrack.org", "Ana Pérez", rol, perfil, referencia, "token");
        return new UsernamePasswordAuthenticationToken(u, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }

    private String pagina(String ruta, UsernamePasswordAuthenticationToken quien) throws Exception {
        return mvc.perform(get(ruta).with(authentication(quien)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void elDonanteVeSuUltimaDonacionEnElCamion() throws Exception {
        when(donaciones.get("/api/donaciones?tamanio=5")).thenReturn(Map.of("elementos", List.of(Map.of(
                "id", "00000000-0000-0000-0000-0000000f0012", "descripcionCorta", "20 unidades de Frazadas",
                "registradaEn", "2026-11-20T12:00:00Z", "estado", "EN_TRASLADO", "estadoEtiqueta", "En traslado",
                "bienes", List.of(Map.of("descripcion", "Frazadas de polar", "cantidad", 20,
                        "fotoUrl", "/api/fotos/demo-bien-12.svg"))))));
        when(incentivos.get("/api/donantes/{id}/metricas", "d1")).thenReturn(Map.of("totalDonaciones", 12,
                "totalBienes", 230, "organizacionesAyudadas", 5, "categoria", "Transformadora"));

        String html = pagina("/donante", como("DONANTE", "HUMANA", "d1"));

        assertThat(html).contains("Tu última donación", "20 unidades de Frazadas", "N.º 000F0012",
                "aria-current=\"step\" class=\"actual\">Camión</li>", ">12<", ">230<", ">5<", "Transformadora");
        assertThat(html).contains("src=\"/fotos/donaciones/demo-bien-12.svg\"", "alt=\"Foto de Frazadas de polar\"");
        assertThat(html).doesNotContain("📦", "🚚");
    }

    @Test
    void laEntidadVeLoQueVieneEnCaminoYCuantoLlegoDeCadaPedido() throws Exception {
        when(donaciones.get("/api/entidades/{id}", "e1")).thenReturn(Map.of("razonSocial", "Comedor Escobar Sonrisas",
                "direccionFormateada", "Tapia de Cruz 650, Belén de Escobar"));
        when(donaciones.lista("/api/entidades/{id}/necesidades", "e1")).thenReturn(List.of(Map.of(
                "descripcion", "Paquetes de fideos secos", "cantidadRequerida", 100, "cantidadRecibida", 40,
                "unidad", "paquetes")));
        when(logistica.lista("/api/entregas")).thenReturn(List.of(
                Map.of("descripcion", "60 paquetes de Fideos secos", "donanteNombre", "Diego Romero",
                        "patente", "AE123BC", "estado", "EN_TRASLADO"),
                Map.of("descripcion", "10 unidades de Sillas", "estado", "ENTREGADA")));

        String html = pagina("/entidad", como("BENEFICIARIA", null, "e1"));

        assertThat(html).contains("Comedor Escobar Sonrisas", "Viene en camino", "60 paquetes de Fideos secos",
                "AE123BC", "aria-current=\"step\" class=\"actual\">Camión</li>", "Paquetes de fideos secos", "40 de 100 paquetes");
        assertThat(html).doesNotContain("📝", "🗺️");
    }
}
