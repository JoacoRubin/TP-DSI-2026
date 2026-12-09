package ar.utn.donatrack.front.admin;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.api.ClienteApi;
import ar.utn.donatrack.front.sesion.UsuarioSesion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Entrega final: la administración descarga en CSV el listado de donaciones con los filtros aplicados. */
@SpringBootTest
@AutoConfigureMockMvc
class ExportacionDonacionesTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private final ClienteApi donaciones = mock(ClienteApi.class);

    private static final String ANA = "aaaaaaaa-0000-0000-0000-000000000001";
    private static final String HOGAR = "eeeeeeee-0000-0000-0000-000000000001";

    private static Map<String, Object> donacion(String descripcion, String entidad) {
        Map<String, Object> d = new HashMap<>();
        d.put("id", "11111111-1111-1111-1111-111111111111");
        d.put("donanteId", ANA);
        d.put("descripcionCorta", descripcion);
        d.put("categoria", "Abrigo y descanso");
        d.put("subcategoria", "Frazadas");
        d.put("cantidadTotal", 20);
        d.put("unidad", "unidades");
        d.put("estadoEtiqueta", "Entregada");
        d.put("registradaEn", "2026-11-10T12:00:00Z");
        d.put("entregadaEn", "2026-11-13T15:00:00Z");
        d.put("entidadId", entidad);
        d.put("depositoNombre", "Campus Mozart 2300");
        return d;
    }

    private static Map<String, Object> pagina(int numero, int totalPaginas, Map<String, Object> donacion) {
        return Map.of("elementos", List.of(donacion), "pagina", numero, "total", totalPaginas, "totalPaginas", totalPaginas);
    }

    @BeforeEach
    void preparar() {
        when(apis.donaciones()).thenReturn(donaciones);
        when(donaciones.get("/api/donaciones?estado=ENTREGADA&pagina=0&tamanio=100"))
                .thenReturn(pagina(0, 2, donacion("20 unidades de Frazadas", HOGAR)));
        when(donaciones.get("/api/donaciones?estado=ENTREGADA&pagina=1&tamanio=100"))
                .thenReturn(pagina(1, 2, donacion("Sillas; mesas", null)));
        when(donaciones.lista(anyString(), any(Object[].class)))
                .thenReturn(List.of(Map.of("id", HOGAR, "razonSocial", "Hogar de Niños Medrano")));
        when(donaciones.get(eq("/api/donantes/{id}"), eq(ANA))).thenReturn(Map.of("nombreVisible", "Ana Pérez"));
    }

    private static UsernamePasswordAuthenticationToken como(String rol) {
        UsuarioSesion u = new UsuarioSesion("u1", "x@donatrack.org", "X", rol, null, "ref", "token");
        return new UsernamePasswordAuthenticationToken(u, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }

    @Test
    void descargaTodasLasPaginasConNombresDeDonanteYEntidad() throws Exception {
        MockHttpServletResponse r = mvc.perform(get("/admin/donaciones/exportar").param("estado", "ENTREGADA")
                .with(authentication(como("ADMIN")))).andExpect(status().isOk()).andReturn().getResponse();

        assertThat(r.getContentType()).startsWith("text/csv");
        assertThat(r.getHeader("Content-Disposition")).startsWith("attachment; filename=\"donaciones-").endsWith(".csv\"");
        String csv = new String(r.getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv.lines().toList()).hasSize(3);
        assertThat(csv).contains("Donación;Categoría;Subcategoría;Cantidad;Unidad;Estado;Depósito;Donante;Entidad;Ingreso;Entrega")
                .contains("20 unidades de Frazadas;Abrigo y descanso;Frazadas;20;unidades;Entregada;Campus Mozart 2300;Ana Pérez;Hogar de Niños Medrano;")
                .contains("\"Sillas; mesas\"");
        // El nombre de cada donante se pide una sola vez aunque aparezca en varias donaciones.
        verify(donaciones, times(1)).get("/api/donantes/{id}", ANA);
    }

    @Test
    void sinSerAdministracionNoSePuedeExportar() throws Exception {
        mvc.perform(get("/admin/donaciones/exportar").with(authentication(como("DONANTE"))))
                .andExpect(status().isForbidden());
    }
}
