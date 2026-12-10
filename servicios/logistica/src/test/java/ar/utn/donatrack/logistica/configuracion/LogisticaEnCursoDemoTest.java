package ar.utn.donatrack.logistica.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;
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

    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-09T15:00:00Z"), ZoneId.of("America/Argentina/Buenos_Aires"));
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
            assertThat(entrega.deposito()).isEqualTo(Deposito.MOZART);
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
        assertThat(entrega(Etapa.ASIGNADA).rutaId()).isNull();
        assertThat(entrega(Etapa.CANCELADA).rutaId()).isNull();
        assertThat(entrega(Etapa.NO_RECIBIDA).motivoNoRecepcion()).isNotBlank();
    }

    @Test
    void elCamionEnCaminoEstaEnElMapaConSuRecorrido() {
        Ruta enCurso = ruta(EstadoRuta.EN_CURSO);
        List<DatosDemo.PosicionDemo> esperado = DatosDemo.recorridoEnCamino(reloj);
        DatosDemo.PosicionDemo ultima = esperado.get(esperado.size() - 1);

        assertThat(enCurso.fecha()).isEqualTo(LocalDate.now(reloj));
        assertThat(enCurso.deposito()).isEqualTo(Deposito.MOZART);
        assertThat(enCurso.iniciadaEn()).isBefore(esperado.get(0).registradaEn().plusSeconds(1));
        assertThat(enCurso.recorrido()).hasSize(esperado.size());
        assertThat(enCurso.ultimaPosicion().latitud()).isEqualTo(ultima.latitud());
        assertThat(enCurso.ultimaPosicion().longitud()).isEqualTo(ultima.longitud());
        assertThat(enCurso.ultimaPosicion().registradaEn()).isEqualTo(ultima.registradaEn());

        Parada parada = enCurso.paradas().get(0);
        assertThat(parada.destino().latitud()).isNotZero();
        assertThat(enCurso.involucraDonante(entrega(Etapa.EN_CAMINO).donanteId())).isTrue();
    }

    @Test
    void laPlanificadaSaleMananaYLaDeLaNoRecibidaYaTermino() {
        assertThat(ruta(EstadoRuta.PLANIFICADA).fecha()).isEqualTo(LocalDate.now(reloj).plusDays(1));
        assertThat(ruta(EstadoRuta.FINALIZADA).finalizadaEn()).isBefore(reloj.instant());
        assertThat(sembrado.rutas()).hasSize(3).allSatisfy(r -> assertThat(r.patente()).isEqualTo(DatosDemo.CAMION_2_PATENTE));
    }
}
