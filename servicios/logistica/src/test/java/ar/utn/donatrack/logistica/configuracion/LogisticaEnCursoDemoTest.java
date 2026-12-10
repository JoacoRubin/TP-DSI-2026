package ar.utn.donatrack.logistica.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.demo.ViajesDemo;
import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.logistica.compartido.infrastructure.web.Vistas;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;
import ar.utn.donatrack.logistica.flota.domain.Camion;
import ar.utn.donatrack.logistica.rutas.domain.EstadoRuta;
import ar.utn.donatrack.logistica.rutas.domain.Parada;
import ar.utn.donatrack.logistica.rutas.domain.Ruta;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static ar.utn.donatrack.contratos.demo.DatosDemo.CAMION_2;
import static ar.utn.donatrack.contratos.demo.DatosDemo.EN_CURSO;
import static org.assertj.core.api.Assertions.assertThat;

/** Entregas y rutas de las donaciones "en curso" de la demo: lo que hace falta para verlas en el mapa. */
class LogisticaEnCursoDemoTest {

    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneId.of("America/Argentina/Buenos_Aires"));
    private final SembradorDatosDemo.EnCurso sembrado = SembradorDatosDemo.enCurso(reloj);
    private final Map<UUID, Entrega> porDonacion = sembrado.entregas().stream()
            .collect(Collectors.toMap(Entrega::donacionId, Function.identity()));

    private Entrega entrega(Etapa etapa) {
        EnCursoDemo e = EN_CURSO.stream().filter(x -> x.etapa() == etapa).findFirst().orElseThrow();
        return porDonacion.get(e.donacion().id());
    }

    private Ruta ruta(EstadoRuta estado) {
        return sembrado.rutas().stream().filter(r -> r.estado() == estado).findFirst().orElseThrow();
    }

    @Test
    void cadaDonacionEnCursoTieneSuEntregaEnElEstadoDeSuEtapa() {
        assertThat(sembrado.entregas()).hasSize(EN_CURSO.size());
        for (EnCursoDemo e : EN_CURSO) {
            Entrega entrega = porDonacion.get(e.donacion().id());
            assertThat(entrega.estado()).as(e.etapa().name()).isEqualTo(EstadoEntrega.valueOf(e.etapa().estadoEntrega()));
            assertThat(entrega.deposito()).isEqualTo(e.deposito());
            assertThat(entrega.entidadId()).isEqualTo(e.destino());
            assertThat(entrega.donanteId()).isEqualTo(e.donacion().donanteId());
            assertThat(entrega.historial()).isNotEmpty();
            assertThat(entrega.historial().get(entrega.historial().size() - 1).estado()).isEqualTo(entrega.estado());
        }
    }

    @Test
    void lasQueYaSalieronOVanASalirTienenCamionYRuta() {
        for (Etapa etapa : List.of(Etapa.PLANIFICADA, Etapa.EN_CAMINO, Etapa.NO_RECIBIDA)) {
            Entrega e = entrega(etapa);
            assertThat(e.camionId()).as(etapa.name()).isEqualTo(CAMION_2);
            assertThat(e.rutaId()).as(etapa.name()).isNotNull();
            Ruta ruta = sembrado.rutas().stream().filter(r -> r.id().equals(e.rutaId())).findFirst().orElseThrow();
            assertThat(ruta.entregaIds()).contains(e.id());
            assertThat(ruta.camionId()).isEqualTo(CAMION_2);
        }
        for (EnCursoDemo enCamino : enCamino()) {
            Entrega e = porDonacion.get(enCamino.donacion().id());
            assertThat(e.camionId()).isEqualTo(enCamino.camion());
            assertThat(e.patente()).isEqualTo(enCamino.patente());
            assertThat(e.rutaId()).isEqualTo(SembradorDatosDemo.rutaEnCamino(enCamino));
        }
        assertThat(entrega(Etapa.ASIGNADA).rutaId()).isNull();
        assertThat(entrega(Etapa.CANCELADA).rutaId()).isNull();
        assertThat(entrega(Etapa.NO_RECIBIDA).motivoNoRecepcion()).isNotBlank();
    }

    @Test
    void cadaEnvioEnCaminoVaEnSuCamionDeSuSedeASuEntidad() {
        for (EnCursoDemo e : enCamino()) {
            Ruta ruta = rutaDe(e);
            assertThat(ruta.estado()).isEqualTo(EstadoRuta.EN_CURSO);
            assertThat(ruta.camionId()).isEqualTo(e.camion());
            assertThat(ruta.patente()).isEqualTo(e.patente());
            assertThat(ruta.deposito()).isEqualTo(e.deposito());
            assertThat(ruta.iniciadaEn()).isEqualTo(e.salida(reloj));
            assertThat(ruta.llegadaEstimada()).isEqualTo(e.llegada());
            assertThat(Vistas.RutaVista.de(ruta).llegadaEstimada()).isEqualTo(e.llegada());
            assertThat(ruta.fecha()).isEqualTo(LocalDate.ofInstant(e.salida(reloj), reloj.getZone()));
            assertThat(ruta.paradas()).singleElement().satisfies(p -> {
                assertThat(p.entidadId()).isEqualTo(e.destino());
                assertThat(p.entregas()).singleElement().satisfies(x -> assertThat(x.donacionId()).isEqualTo(e.donacion().id()));
            });
            assertThat(ruta.involucraDonante(e.donacion().donanteId())).isTrue();
        }
    }

    @Test
    void yaVieneAndandoDesdeQueSalio() {
        for (EnCursoDemo e : enCamino()) {
            Ruta ruta = rutaDe(e);
            List<DatosDemo.PosicionDemo> esperado = ViajesDemo.recorrido(e.tramo(reloj), reloj.instant());
            DatosDemo.PosicionDemo ultima = esperado.get(esperado.size() - 1);
            assertThat(ruta.recorrido()).hasSize(esperado.size());
            assertThat(ruta.recorrido().get(0).latitud()).isEqualTo(e.deposito().latitud());
            assertThat(ruta.ultimaPosicion().latitud()).isEqualTo(ultima.latitud());
            assertThat(ruta.ultimaPosicion().longitud()).isEqualTo(ultima.longitud());
            assertThat(ruta.ultimaPosicion().registradaEn()).isEqualTo(ultima.registradaEn());
            assertThat(ViajesDemo.avance(e.tramo(reloj), reloj.instant())).isBetween(0.0, 1.0);
        }
    }

    @Test
    void losCamionesDeViajeNoQuedanDisponiblesParaPlanificar() {
        List<Camion> flota = SembradorDatosDemo.flota();
        assertThat(flota).extracting(Camion::id).doesNotHaveDuplicates()
                .contains(DatosDemo.CAMION_1, CAMION_2)
                .containsAll(DatosDemo.CAMIONES_DE_VIAJE.stream().map(DatosDemo.CamionDemo::id).toList());
        // En Medrano sólo queda el camión 1: la demo de Ana tiene que caer en él.
        assertThat(flota).filteredOn(Camion::activo).extracting(Camion::id).containsExactlyInAnyOrder(DatosDemo.CAMION_1, CAMION_2);
        assertThat(flota).filteredOn(c -> !c.activo()).allSatisfy(c -> assertThat(c.deposito()).isIn(Deposito.MEDRANO, Deposito.MOZART));
    }

    private List<EnCursoDemo> enCamino() {
        return EN_CURSO.stream().filter(e -> e.etapa() == Etapa.EN_CAMINO).toList();
    }

    private Ruta rutaDe(EnCursoDemo e) {
        return sembrado.rutas().stream().filter(r -> r.id().equals(SembradorDatosDemo.rutaEnCamino(e))).findFirst().orElseThrow();
    }

    @Test
    void laPlanificadaSaleMananaYLaDeLaNoRecibidaYaTermino() {
        assertThat(ruta(EstadoRuta.PLANIFICADA).fecha()).isEqualTo(LocalDate.now(reloj).plusDays(1));
        assertThat(ruta(EstadoRuta.FINALIZADA).finalizadaEn()).isBefore(reloj.instant());
        assertThat(sembrado.rutas()).hasSize(2 + enCamino().size()).extracting(Ruta::id).doesNotHaveDuplicates();
        assertThat(ruta(EstadoRuta.PLANIFICADA).patente()).isEqualTo(DatosDemo.CAMION_2_PATENTE);
        assertThat(ruta(EstadoRuta.FINALIZADA).patente()).isEqualTo(DatosDemo.CAMION_2_PATENTE);
    }
}
