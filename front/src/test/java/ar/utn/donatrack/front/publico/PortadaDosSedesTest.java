package ar.utn.donatrack.front.publico;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.api.ClienteApi;
import ar.utn.donatrack.front.api.ServicioNoDisponible;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** La portada muestra los depósitos reales (los que publica Logística) con la vista de cada sede de la UTN FRBA. */
@SpringBootTest
@AutoConfigureMockMvc
public class PortadaDosSedesTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    Apis apis;

    private final ClienteApi logistica = mock(ClienteApi.class);

    public static final List<Map<String, Object>> DEPOSITOS = List.of(
            Map.of("codigo", "MEDRANO", "nombre", "Medrano 951", "direccion", "Av. Medrano 951", "barrio", "Almagro",
                    "latitud", -34.5986, "longitud", -58.4202),
            Map.of("codigo", "MOZART", "nombre", "Campus Mozart 2300", "direccion", "Mozart 2300", "barrio", "Villa Lugano",
                    "latitud", -34.6596, "longitud", -58.468));

    @BeforeEach
    void preparar() {
        when(apis.logistica()).thenReturn(logistica);
        ClienteApi incentivos = mock(ClienteApi.class);
        when(incentivos.get(anyString())).thenReturn(Map.of("entradas", List.of()));
        when(apis.incentivos()).thenReturn(incentivos);
        when(logistica.lista(anyString(), any(), any())).thenReturn(List.of());
    }

    @Test
    void muestraLasDosSedesConSuVistaDeLaCalleYElSimuladorInvitaARegistrarse() throws Exception {
        when(logistica.lista("/api/publico/depositos")).thenReturn(DEPOSITOS);

        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Campus Mozart 2300"), containsString("Medrano 951"),
                        containsString("data-deposito=\"MOZART\""), containsString("data-deposito=\"MEDRANO\""),
                        containsString("https://www.google.com/maps/embed?pb="),
                        containsString("id=\"simulador\""), containsString("href=\"/registro\""))));
    }

    @Test
    void elSimuladorOfreceLasCategoriasRealesDelCatalogo() throws Exception {
        when(logistica.lista("/api/publico/depositos")).thenReturn(DEPOSITOS);
        ClienteApi donaciones = mock(ClienteApi.class);
        when(donaciones.lista("/api/categorias")).thenReturn(List.of(
                Map.of("id", "c1", "nombre", "Abrigo y descanso"), Map.of("id", "c2", "nombre", "Mobiliario")));
        when(apis.donaciones()).thenReturn(donaciones);

        mvc.perform(get("/")).andExpect(content().string(allOf(
                containsString("data-categoria=\"Abrigo y descanso\""), containsString("data-categoria=\"Mobiliario\""))));
    }

    @Test
    void siLogisticaNoRespondeLaPortadaCargaIgualSinInventarSedes() throws Exception {
        when(logistica.lista("/api/publico/depositos")).thenThrow(new ServicioNoDisponible("logistica", null));

        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("Cada donación"),
                        not(containsString("maps/embed")), not(containsString("Campus Mozart")))));
    }
}
