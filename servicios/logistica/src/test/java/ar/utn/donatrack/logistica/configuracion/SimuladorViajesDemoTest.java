package ar.utn.donatrack.logistica.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.demo.DatosDemo.PosicionDemo;
import ar.utn.donatrack.contratos.demo.ViajesDemo;
import ar.utn.donatrack.logistica.rutas.application.RegistrarPosicion;
import ar.utn.donatrack.logistica.rutas.domain.EstadoRuta;
import ar.utn.donatrack.logistica.rutas.domain.Posicion;
import ar.utn.donatrack.logistica.rutas.domain.Ruta;
import ar.utn.donatrack.logistica.rutas.domain.RutaRepositorio;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ar.utn.donatrack.contratos.demo.DatosDemo.EN_CURSO;
import static ar.utn.donatrack.contratos.demo.DatosDemo.LLEGADA_EN_CAMINO;
import static ar.utn.donatrack.contratos.demo.DatosDemo.ZONA;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Los camiones en camino de la demo se mueven solos, en tiempo real, hasta su entidad: cada tanto el simulador
 * reporta la posición que le toca a cada uno, por el mismo caso de uso que el GPS del chofer.
 */
class SimuladorViajesDemoTest {

    private final Clock siembra = Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneId.of("America/Argentina/Buenos_Aires"));
    private final Rutas rutas = new Rutas();
    private final List<EnCursoDemo> enCamino = EN_CURSO.stream().filter(e -> e.etapa() == Etapa.EN_CAMINO).toList();

    private SimuladorViajesDemo simuladorA(Duration despues) {
        Clock reloj = Clock.offset(siembra, despues);
        return new SimuladorViajesDemo(rutas, new RegistrarPosicion(rutas, reloj), reloj);
    }

    private void sembrar() {
        SembradorDatosDemo.enCurso(siembra).rutas().forEach(rutas::guardar);
    }

    private Ruta ruta(EnCursoDemo e) {
        return rutas.buscar(SembradorDatosDemo.rutaEnCamino(e)).orElseThrow();
    }

    @Test
    void reportaLaPosicionQueLeTocaACadaCamion() {
        sembrar();
        Duration despues = Duration.ofMinutes(30);
        Map<UUID, Integer> puntos = new LinkedHashMap<>();
        enCamino.forEach(e -> puntos.put(e.camion(), ruta(e).recorrido().size()));

        assertThat(simuladorA(despues).avanzar()).isEqualTo(enCamino.size());

        Instant t = siembra.instant().plus(despues);
        for (EnCursoDemo e : enCamino) {
            PosicionDemo esperada = ViajesDemo.posicionEn(e.tramo(siembra), t);
            Posicion ultima = ruta(e).ultimaPosicion();
            assertThat(ultima.latitud()).as(e.patente()).isEqualTo(esperada.latitud());
            assertThat(ultima.longitud()).as(e.patente()).isEqualTo(esperada.longitud());
            assertThat(ultima.registradaEn()).isEqualTo(t);
            assertThat(ruta(e).recorrido()).hasSize(puntos.get(e.camion()) + 1);
        }
        assertThat(rutas.posicionesGuardadas).isEqualTo(enCamino.size());
    }

    @Test
    void elQueLlegoSeQuedaEnLaPuertaYNoSigueLlenandoElRecorrido() {
        sembrar();
        // El día siguiente a la llegada, contado desde la siembra: así no depende de qué fecha tenga la demo.
        Duration despuesDeLlegar = Duration.between(siembra.instant(),
                LLEGADA_EN_CAMINO.plusDays(1).atStartOfDay(ZONA).toInstant());

        simuladorA(despuesDeLlegar).avanzar();
        for (EnCursoDemo e : enCamino) {
            Posicion ultima = ruta(e).ultimaPosicion();
            assertThat(ruta(e).estado()).isEqualTo(EstadoRuta.EN_CURSO); // espera la confirmación de la entidad
            assertThat(ultima.latitud()).isEqualTo(e.tramo(siembra).latDestino());
            assertThat(ultima.longitud()).isEqualTo(e.tramo(siembra).lonDestino());
            assertThat(ultima.velocidadKmh()).isZero();
        }
        int guardadas = rutas.posicionesGuardadas;

        assertThat(simuladorA(despuesDeLlegar.plusMinutes(30)).avanzar()).isZero();
        assertThat(rutas.posicionesGuardadas).isEqualTo(guardadas);
    }

    @Test
    void siAlguienTerminoUnaRutaEsaSeQuedaQuieta() {
        sembrar();
        Ruta terminada = ruta(enCamino.get(0));
        terminada.finalizar(siembra.instant());
        rutas.guardar(terminada);
        int puntos = terminada.recorrido().size();

        assertThat(simuladorA(Duration.ofMinutes(30)).avanzar()).isEqualTo(enCamino.size() - 1);
        assertThat(ruta(enCamino.get(0)).recorrido()).hasSize(puntos);
    }

    @Test
    void noTocaLasRutasDeVerdad() {
        sembrar();
        Ruta deVerdad = new Ruta(UUID.randomUUID(), null, UUID.randomUUID(), "AE123BC", List.of(), EstadoRuta.EN_CURSO,
                siembra.instant(), null, null, List.of(), siembra.instant(), null);
        rutas.guardar(deVerdad);

        simuladorA(Duration.ofMinutes(30)).avanzar();

        assertThat(rutas.buscar(deVerdad.id()).orElseThrow().recorrido()).isEmpty();
    }

    @Test
    void sinLasRutasSembradasNoHaceNada() {
        assertThat(simuladorA(Duration.ofMinutes(30)).avanzar()).isZero();
        assertThat(rutas.posicionesGuardadas).isZero();
    }

    /** Repositorio en memoria: lo justo para el simulador. */
    static class Rutas implements RutaRepositorio {
        final Map<UUID, Ruta> datos = new LinkedHashMap<>();
        int posicionesGuardadas;

        public Optional<Ruta> buscar(UUID id) { return Optional.ofNullable(datos.get(id)); }
        public void guardar(Ruta r) { datos.put(r.id(), r); }
        public void guardarPosicion(Ruta r) { posicionesGuardadas++; datos.put(r.id(), r); }
        public List<Ruta> enEstados(List<EstadoRuta> estados) { return datos.values().stream().filter(r -> estados.contains(r.estado())).toList(); }
        public List<Ruta> activasDeDonante(UUID donanteId) { return List.of(); }
        public List<Ruta> activasDeEntidad(UUID entidadId) { return List.of(); }
        public List<Ruta> dePatente(String patente, List<EstadoRuta> estados) { return List.of(); }
        public List<Ruta> recientes(int limite) { return List.of(); }
    }
}
