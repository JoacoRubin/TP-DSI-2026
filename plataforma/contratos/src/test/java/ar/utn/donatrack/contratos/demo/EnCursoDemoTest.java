package ar.utn.donatrack.contratos.demo;

import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.depositos.Deposito;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static ar.utn.donatrack.contratos.demo.DatosDemo.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Donaciones "en curso" para la demo: cada una quieta en una etapa del circuito, para mostrar badges,
 * filtros y un camión en el mapa sin depender de nada en vivo. Donaciones, Logística e Incentivos las
 * siembran con los mismos ids.
 */
class EnCursoDemoTest {

    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-09T15:00:00Z"), ZoneId.of("America/Argentina/Buenos_Aires"));

    @Test
    void cubreTodasLasEtapasQueSeVenQuietas() {
        Set<Etapa> etapas = EN_CURSO.stream().map(EnCursoDemo::etapa).collect(Collectors.toSet());
        assertThat(etapas).isEqualTo(EnumSet.allOf(Etapa.class));
    }

    @Test
    void cadaEtapaDiceEnQueEstadoQuedanLaDonacionYSuEntrega() {
        assertThat(Etapa.ASIGNADA.estadoDonacion()).isEqualTo("ASIGNADA");
        assertThat(Etapa.ASIGNADA.estadoEntrega()).isEqualTo("PENDIENTE");
        assertThat(Etapa.PLANIFICADA.estadoDonacion()).isEqualTo("LISTA_PARA_ENTREGAR");
        assertThat(Etapa.PLANIFICADA.estadoEntrega()).isEqualTo("PLANIFICADA");
        assertThat(Etapa.EN_CAMINO.estadoDonacion()).isEqualTo("EN_TRASLADO");
        assertThat(Etapa.EN_CAMINO.estadoEntrega()).isEqualTo("EN_TRASLADO");
        assertThat(Etapa.NO_RECIBIDA.estadoDonacion()).isEqualTo("ENTREGA_FALLIDA");
        assertThat(Etapa.NO_RECIBIDA.estadoEntrega()).isEqualTo("NO_RECIBIDA");
        assertThat(Etapa.CANCELADA.estadoDonacion()).isEqualTo("EN_DEPOSITO");
        assertThat(Etapa.CANCELADA.estadoEntrega()).isEqualTo("CANCELADA");
    }

    @Test
    void losIdsNoSeCruzanConLaHistoriaNiConLaDonacionDelRecorrido() {
        Set<UUID> historia = HISTORIA.stream().map(DonacionDemo::id).collect(Collectors.toSet());
        List<UUID> enCurso = EN_CURSO.stream().map(e -> e.donacion().id()).toList();
        assertThat(enCurso).doesNotHaveDuplicates().doesNotContainAnyElementsOf(historia)
                .doesNotContain(DONACION_RECORRIDO);
    }

    @Test
    void todasSalenDeMozartParaNoMezclarseConLaRutaDeAnaEnMedrano() {
        assertThat(EN_CURSO).allSatisfy(e -> {
            assertThat(e.deposito()).isEqualTo(Deposito.MOZART);
            assertThat(e.camion()).isEqualTo(CAMION_2);
            assertThat(e.patente()).isEqualTo(CAMION_2_PATENTE);
            assertThat(e.donacion().donanteId()).isNotEqualTo(DONANTE_ANA);
        });
    }

    @Test
    void elDestinoEsUnaEntidadDemoConCoordenadas() {
        Set<UUID> entidades = ENTIDADES.stream().map(EntidadDemo::id).collect(Collectors.toSet());
        Set<UUID> donantes = DONANTES.stream().map(DonanteDemo::id).collect(Collectors.toSet());
        assertThat(EN_CURSO).allSatisfy(e -> {
            assertThat(entidades).contains(e.destino());
            assertThat(donantes).contains(e.donacion().donanteId());
            // no cuentan como entregadas: si no, la historia y las insignias las tomarían como recibidas
            assertThat(e.donacion().entregada()).isFalse();
        });
    }

    @Test
    void elCamionEnCaminoYaRecorrioParteDelTrayectoYReportoHaceInstantes() {
        EnCursoDemo enCamino = EN_CURSO.stream().filter(e -> e.etapa() == Etapa.EN_CAMINO).findFirst().orElseThrow();
        List<PosicionDemo> recorrido = recorridoEnCamino(reloj);
        assertThat(recorrido).hasSizeGreaterThanOrEqualTo(6);

        PosicionDemo primera = recorrido.get(0);
        assertThat(primera.latitud()).isEqualTo(Deposito.MOZART.latitud());
        assertThat(primera.longitud()).isEqualTo(Deposito.MOZART.longitud());

        EntidadDemo destino = ENTIDADES.stream().filter(x -> x.id().equals(enCamino.destino())).findFirst().orElseThrow();
        PosicionDemo ultima = recorrido.get(recorrido.size() - 1);
        double total = distancia(Deposito.MOZART.latitud(), Deposito.MOZART.longitud(), destino.latitud(), destino.longitud());
        double falta = distancia(ultima.latitud(), ultima.longitud(), destino.latitud(), destino.longitud());
        assertThat(falta / total).as("va por la mitad del camino").isBetween(0.25, 0.6);

        for (int i = 1; i < recorrido.size(); i++) {
            assertThat(recorrido.get(i).registradaEn()).isAfter(recorrido.get(i - 1).registradaEn());
        }
        assertThat(ultima.registradaEn()).isBefore(reloj.instant())
                .isAfter(reloj.instant().minusSeconds(120));
    }

    private static double distancia(double lat1, double lon1, double lat2, double lon2) {
        return Math.hypot(lat1 - lat2, lon1 - lon2);
    }
}
