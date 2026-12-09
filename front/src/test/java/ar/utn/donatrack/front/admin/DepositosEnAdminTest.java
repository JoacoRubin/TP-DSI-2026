package ar.utn.donatrack.front.admin;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.api.ClienteApi;
import ar.utn.donatrack.front.publico.PortadaDosSedesTest;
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

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

/** Con dos depósitos, la administración indica dónde recibió cada carga y de dónde sale cada camión. */
@SpringBootTest
@AutoConfigureMockMvc
class DepositosEnAdminTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private static final String DONANTE = "00000000-0000-0000-0000-0000000d0001";
    private final ClienteApi donaciones = mock(ClienteApi.class);
    private final ClienteApi logistica = mock(ClienteApi.class);

    private static UsernamePasswordAuthenticationToken admin() {
        UsuarioSesion u = new UsuarioSesion("u1", "admin@donatrack.org", "Admin", "ADMIN", null, "ref", "token");
        return new UsernamePasswordAuthenticationToken(u, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @BeforeEach
    void preparar() {
        when(apis.donaciones()).thenReturn(donaciones);
        when(apis.logistica()).thenReturn(logistica);
        when(logistica.lista("/api/publico/depositos")).thenReturn(PortadaDosSedesTest.DEPOSITOS);
        when(donaciones.get(anyString(), any())).thenReturn(Map.of("id", DONANTE, "nombreVisible", "Ana Pérez", "email", "ana@donatrack.org",
                "tipoDocumento", "DNI", "numeroDocumento", "30123456"));
        when(donaciones.lista(anyString())).thenReturn(List.of());
        when(logistica.lista("/api/camiones")).thenReturn(List.of());
    }

    @Test
    void laCargaSeRegistraEnElDepositoElegido() throws Exception {
        mvc.perform(get("/admin/donaciones/nueva").param("donanteId", DONANTE).with(authentication(admin())))
                .andExpect(content().string(allOf(containsString("name=\"deposito\""),
                        containsString("value=\"MOZART\""), containsString("Campus Mozart 2300"))));

        mvc.perform(multipart("/admin/donaciones").param("donanteId", DONANTE).param("deposito", "MOZART")
                .param("bienes[0].indice", "0").param("bienes[0].descripcion", "Silla")
                .param("bienes[0].subcategoriaId", "s1").param("bienes[0].cantidad", "3")
                .with(authentication(admin())).with(csrf()));

        verify(donaciones).postLista(eq("/api/donaciones"), argThat(c -> "MOZART".equals(((Map<?, ?>) c).get("deposito"))));
    }

    /** Con dos sedes, el listado dice dónde está cada donación (antes había que abrir una por una). */
    @Test
    void elListadoDeDonacionesMuestraElDepositoDeCadaUna() throws Exception {
        Map<String, Object> sillas = new java.util.HashMap<>(Map.of(
                "id", "11111111-1111-1111-1111-111111111111", "descripcionCorta", "12 unidades de Sillas", "categoria", "Mobiliario",
                "registradaEn", "2026-12-09T12:00:00Z", "estado", "EN_DEPOSITO", "estadoEtiqueta", "En depósito",
                "deposito", "MOZART", "depositoNombre", "Campus Mozart 2300"));
        sillas.put("fechaVencimiento", null);
        when(donaciones.get("/api/donaciones?pagina=0&tamanio=15"))
                .thenReturn(Map.of("elementos", List.of(sillas), "pagina", 0, "total", 1, "totalPaginas", 1));

        mvc.perform(get("/admin/donaciones").with(authentication(admin())))
                .andExpect(content().string(allOf(containsString("<th>Depósito</th>"),
                        containsString("data-etiqueta=\"Depósito\">Campus Mozart 2300<"))));
    }

    /** Auditoría H10: si el lote de una sede no llega al planificador, la otra sale igual y se avisa cuál quedó. */
    @Test
    void siUnLoteNoLlegaAlPlanificadorSeAvisaQueVuelveALaCola() throws Exception {
        when(logistica.post("/api/planificaciones", null)).thenReturn(Map.of("lotesEnviados", 1, "lotesFallidos", 1));

        mvc.perform(post("/admin/logistica/planificacion").with(csrf()).with(authentication(admin())))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash()
                        .attribute("aviso", org.hamcrest.Matchers.hasEntry(org.hamcrest.Matchers.equalTo("mensaje"),
                                allOf(containsString("Se envió 1 lote"), containsString("1 lote no llegó al planificador")))));
    }

    @Test
    void elCamionSeRegistraEnSuDeposito() throws Exception {
        mvc.perform(get("/admin/camiones").with(authentication(admin())))
                .andExpect(content().string(allOf(containsString("name=\"deposito\""), containsString("Campus Mozart 2300"))));

        mvc.perform(post("/admin/camiones").param("patente", "AB123CD").param("volumenM3", "20").param("alturaM", "3")
                .param("cargaKg", "3500").param("deposito", "MOZART").with(authentication(admin())).with(csrf()));

        verify(logistica).post(eq("/api/camiones"), argThat(c -> "MOZART".equals(((Map<?, ?>) c).get("deposito"))));
    }

    /** Auditoría: con Logística caída el selector desaparecía y la carga quedaba en Medrano sin que nadie lo eligiera. */
    @Test
    void sinElCatalogoDeDepositosLaCargaQuedaFrenadaYLoAvisa() throws Exception {
        when(logistica.lista("/api/publico/depositos"))
                .thenThrow(new ar.utn.donatrack.front.api.ServicioNoDisponible("logística", null));

        mvc.perform(get("/admin/donaciones/nueva").param("donanteId", DONANTE).with(authentication(admin())))
                .andExpect(content().string(allOf(containsString("No pudimos consultar los depósitos"),
                        containsString("type=\"submit\" disabled"))));
    }

    @Test
    void unaCargaSinDepositoNoSeRegistra() throws Exception {
        mvc.perform(multipart("/admin/donaciones").param("donanteId", DONANTE)
                .param("bienes[0].indice", "0").param("bienes[0].descripcion", "Silla")
                .param("bienes[0].subcategoriaId", "s1").param("bienes[0].cantidad", "3")
                .with(authentication(admin())).with(csrf()))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl(
                        "/admin/donaciones/nueva?donanteId=" + DONANTE))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash()
                        .attribute("aviso", org.hamcrest.Matchers.hasEntry(org.hamcrest.Matchers.equalTo("mensaje"), containsString("depósito"))));

        verify(donaciones, org.mockito.Mockito.never()).postLista(anyString(), any());
    }
}
