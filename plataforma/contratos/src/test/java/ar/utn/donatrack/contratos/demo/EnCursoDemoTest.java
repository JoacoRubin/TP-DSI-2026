package ar.utn.donatrack.contratos.demo;

import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.depositos.Deposito;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Instant;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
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

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZONA);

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
    void lasQuietasSalenDeMozartEnElCamion2YNingunaTocaElRecorridoDeAna() {
        // Los fideos de Ana y el camión 1 son del recorrido en vivo: acá no aparecen.
        assertThat(EN_CURSO).allSatisfy(e -> {
            assertThat(e.donacion().id()).isNotEqualTo(DONACION_RECORRIDO);
            assertThat(e.camion()).isNotEqualTo(CAMION_1);
        });
        assertThat(EN_CURSO).filteredOn(e -> e.etapa() != Etapa.EN_CAMINO).allSatisfy(e -> {
            assertThat(e.deposito()).isEqualTo(Deposito.MOZART);
            assertThat(e.camion()).isEqualTo(CAMION_2);
            assertThat(e.patente()).isEqualTo(CAMION_2_PATENTE);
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
    void cadaEntidadRecibeDosCamionesOMasDeLasDosSedes() {
        Map<UUID, List<EnCursoDemo>> porEntidad = enCamino().stream().collect(Collectors.groupingBy(EnCursoDemo::destino));
        assertThat(porEntidad.keySet()).containsExactlyInAnyOrderElementsOf(ENTIDADES.stream().map(EntidadDemo::id).toList());
        porEntidad.forEach((entidad, envios) -> {
            assertThat(envios).as("envíos a " + entidad).hasSizeGreaterThanOrEqualTo(2);
            assertThat(envios).extracting(EnCursoDemo::deposito).contains(Deposito.MEDRANO, Deposito.MOZART);
        });
    }

    @Test
    void cadaCamionVaAUnSoloDestinoYNingunoEsElDeLaDemoDeAna() {
        assertThat(enCamino()).extracting(EnCursoDemo::camion).doesNotHaveDuplicates().doesNotContain(CAMION_1);
        assertThat(enCamino()).extracting(EnCursoDemo::patente).doesNotHaveDuplicates()
                .allSatisfy(p -> assertThat(p).matches("[A-Z]{2}\\d{3}[A-Z]{2}"));
        assertThat(CAMIONES_DE_VIAJE).extracting(CamionDemo::id)
                .containsExactlyInAnyOrderElementsOf(enCamino().stream().map(EnCursoDemo::camion).filter(c -> !c.equals(CAMION_2)).toList());
    }

    @Test
    void cadaDonanteTieneDosCamionesOMasEnCaminoAnaIncluida() {
        Map<UUID, Long> porDonante = enCamino().stream()
                .collect(Collectors.groupingBy(e -> e.donacion().donanteId(), Collectors.counting()));
        assertThat(porDonante.keySet()).containsExactlyInAnyOrderElementsOf(DONANTES.stream().map(DonanteDemo::id).toList());
        assertThat(porDonante.values()).allSatisfy(n -> assertThat(n).isGreaterThanOrEqualTo(2));
    }

    @Test
    void todosLleganEl20DeDiciembreYSalieronAntesDeGenerarLosDatos() {
        // La presentación es el jueves 17/12 a las 21: tienen que seguir andando por lo menos hasta el sábado 19/12.
        assertThat(enCamino()).allSatisfy(e -> {
            assertThat(LocalDate.ofInstant(e.llegada(), ZONA)).isEqualTo(LocalDate.of(2026, 12, 20));
            assertThat(e.salida(reloj)).isBefore(reloj.instant()).isBefore(e.llegada());
            // La donación ya estaba asignada y lista: registrada con tiempo antes de salir.
            assertThat(e.donacion().registradaEn(reloj)).isBefore(e.salida(reloj).minus(Duration.ofDays(1)));
        });
        assertThat(enCamino()).extracting(e -> e.salida(reloj)).doesNotHaveDuplicates();
    }

    private static List<EnCursoDemo> enCamino() {
        return EN_CURSO.stream().filter(e -> e.etapa() == Etapa.EN_CAMINO).toList();
    }

    @Test
    void laPrimeraSigueSiendoLaCamperaDeMartinAlHogar() {
        // El README y el clip 1 del guion la usan para mostrar el seguimiento de una persona donante.
        EnCursoDemo primera = EN_CURSO.get(0);
        assertThat(primera.etapa()).isEqualTo(Etapa.EN_CAMINO);
        assertThat(primera.destino()).isEqualTo(ENTIDAD_HOGAR);
        assertThat(primera.donacion().donanteId()).isEqualTo(DONANTE_MARTIN);
    }
}
