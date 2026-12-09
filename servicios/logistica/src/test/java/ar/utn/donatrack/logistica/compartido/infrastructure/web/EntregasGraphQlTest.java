package ar.utn.donatrack.logistica.compartido.infrastructure.web;

import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.logistica.entregas.domain.DetalleDonacion;
import ar.utn.donatrack.logistica.entregas.domain.Destino;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;
import ar.utn.donatrack.logistica.entregas.domain.FiltroEntregas;
import ar.utn.donatrack.logistica.entregas.domain.Pagina;
import ar.utn.donatrack.logistica.rutas.application.ConsultasLogistica;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.GraphQlTest;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(EntregasGraphQl.class)
class EntregasGraphQlTest {

    @Autowired
    GraphQlTester graphQl;
    @MockitoBean
    ConsultasLogistica consultas;

    private final UUID escuela = UUID.randomUUID();

    private Entrega entrega() {
        return Entrega.nueva(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Ana", escuela,
                new Destino("Escuela 12", "Ruta 6 km 32", -35.05, -58.76),
                new DetalleDonacion("6 unidades de Sillas", "Sillas", 6, "unidades"), 30, 1.2,
                Instant.parse("2026-11-10T12:00:00Z"));
    }

    @Test
    void filtraDinamicamenteYDevuelveSoloLosCamposPedidos() {
        when(consultas.buscarEntregas(any(), anyInt(), anyInt())).thenReturn(new Pagina<>(List.of(entrega()), 41, 2, 20));

        Map<String, Object> respuesta = graphQl.document("""
                        query($entidad: ID) {
                          entregas(filtro: { estados: [PENDIENTE, PLANIFICADA], entidadId: $entidad, texto: "sillas",
                                             desde: "2026-11-01T00:00:00Z" }, pagina: 2) {
                            total
                            elementos { entidadNombre descripcion estado }
                          }
                        }""")
                .variable("entidad", escuela.toString())
                .execute()
                .path("entregas").entity(Map.class).get();

        assertThat(respuesta).containsEntry("total", 41);
        assertThat((List<?>) respuesta.get("elementos")).singleElement()
                .isEqualTo(Map.of("entidadNombre", "Escuela 12", "descripcion", "6 unidades de Sillas", "estado", "PENDIENTE"));

        ArgumentCaptor<FiltroEntregas> filtro = ArgumentCaptor.forClass(FiltroEntregas.class);
        verify(consultas).buscarEntregas(filtro.capture(), eq(2), eq(20));
        assertThat(filtro.getValue().estados()).containsExactlyInAnyOrder(EstadoEntrega.PENDIENTE, EstadoEntrega.PLANIFICADA);
        assertThat(filtro.getValue().entidadId()).isEqualTo(escuela);
        assertThat(filtro.getValue().texto()).isEqualTo("sillas");
        assertThat(filtro.getValue().desde()).isEqualTo(Instant.parse("2026-11-01T00:00:00Z"));
    }

    /** Informe de pruebas (problema 7): una fecha inválida en el filtro devolvía INTERNAL_ERROR sin detalle. */
    @Test
    void unaFechaInvalidaEsUnErrorDeValidacionLegible() {
        graphQl.document("{ entregas(filtro: { desde: \"ayer\" }) { total } }")
                .execute()
                .errors().satisfy(errores -> assertThat(errores).singleElement().satisfies(e -> {
                    assertThat(e.getErrorType()).isEqualTo(org.springframework.graphql.execution.ErrorType.BAD_REQUEST);
                    assertThat(e.getMessage()).contains("desde").contains("ISO-8601");
                }));
    }

    /** Auditoría B-01: un id mal formado o una fecha fuera de rango daban INTERNAL_ERROR (BindException, Instant→Date). */
    @Test
    void unIdMalFormadoOUnaFechaFueraDeRangoSonErroresDeValidacion() {
        when(consultas.buscarEntregas(any(), anyInt(), anyInt())).thenReturn(new Pagina<>(List.of(), 0, 0, 20));

        graphQl.document("{ entregas(filtro: { entidadId: \"xyz\" }) { total } }").execute()
                .errors().satisfy(errores -> assertThat(errores).singleElement().satisfies(e -> {
                    assertThat(e.getErrorType()).isEqualTo(org.springframework.graphql.execution.ErrorType.BAD_REQUEST);
                    assertThat(e.getMessage()).contains("'entidadId'").doesNotContain("$."); // sin la ruta interna del binder
                }));
        graphQl.document("{ entregas(filtro: { desde: \"+999999999-12-31T23:59:59Z\" }) { total } }").execute()
                .errors().satisfy(errores -> assertThat(errores).singleElement().satisfies(e -> {
                    assertThat(e.getErrorType()).isEqualTo(org.springframework.graphql.execution.ErrorType.BAD_REQUEST);
                    assertThat(e.getMessage()).contains("desde");
                }));
    }

    /** Auditoría B-03: GraphQL no mostraba el depósito de cada entrega ni permitía filtrar por sede (REST sí). */
    @Test
    void muestraElDepositoYFiltraPorSede() {
        Entrega deMozart = Entrega.nueva(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Ana", escuela,
                new Destino("Escuela 12", "x", -35, -58), new DetalleDonacion("Sillas", "Sillas", 6, "u"), 30, 1.2,
                Deposito.MOZART, Instant.parse("2026-11-10T12:00:00Z"));
        when(consultas.buscarEntregas(any(), anyInt(), anyInt())).thenReturn(new Pagina<>(List.of(deMozart), 1, 0, 20));

        graphQl.document("{ entregas(filtro: { deposito: MOZART }) { elementos { deposito depositoNombre } } }").execute()
                .path("entregas.elementos[0]").entity(Map.class)
                .isEqualTo(Map.of("deposito", "MOZART", "depositoNombre", "Campus Mozart 2300"));

        ArgumentCaptor<FiltroEntregas> filtro = ArgumentCaptor.forClass(FiltroEntregas.class);
        verify(consultas).buscarEntregas(filtro.capture(), eq(0), eq(20));
        assertThat(filtro.getValue().deposito()).isEqualTo(Deposito.MOZART);
    }

    @Test
    void sinFiltroUsaLosValoresPorDefecto() {
        when(consultas.buscarEntregas(any(), anyInt(), anyInt())).thenReturn(new Pagina<>(List.of(), 0, 0, 20));

        graphQl.document("{ entregas { total } }").execute().path("entregas.total").entity(Integer.class).isEqualTo(0);

        verify(consultas).buscarEntregas(eq(FiltroEntregas.sinFiltros()), eq(0), eq(20));
    }
}
