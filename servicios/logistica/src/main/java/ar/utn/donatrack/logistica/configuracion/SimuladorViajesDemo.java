package ar.utn.donatrack.logistica.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.demo.DatosDemo.PosicionDemo;
import ar.utn.donatrack.contratos.demo.ViajesDemo;
import ar.utn.donatrack.logistica.compartido.application.Actor;
import ar.utn.donatrack.logistica.rutas.application.RegistrarPosicion;
import ar.utn.donatrack.logistica.rutas.domain.EstadoRuta;
import ar.utn.donatrack.logistica.rutas.domain.Parada;
import ar.utn.donatrack.logistica.rutas.domain.Posicion;
import ar.utn.donatrack.logistica.rutas.domain.Ruta;
import ar.utn.donatrack.logistica.rutas.domain.RutaRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.UUID;
import java.util.stream.Collectors;

import static ar.utn.donatrack.contratos.demo.DatosDemo.EN_CURSO;

/**
 * Sólo para la demo (perfil {@code local}): mueve los camiones en camino sembrados, que circulan por su zona
 * mientras la zona avanza de su sede a su entidad hasta el 15/12 ({@link ViajesDemo}). Así cada entidad y cada donante con un envío arriba lo ven avanzar en
 * <em>Seguimiento</em> sin que ningún chofer tenga abierta su pantalla.
 * <p>
 * Reporta por {@link RegistrarPosicion}, el mismo caso de uso que el GPS real: valida igual y guarda igual. Cada
 * 10 segundos, lo mismo que tarda el mapa en refrescarse, así se lo ve andar; el recorrido guarda los últimos
 * {@code Ruta.MAX_RECORRIDO} puntos. Al llegar se queda en la puerta sin reportar más, hasta que la
 * entidad confirme; si alguien finaliza la ruta, se queda quieto. Las rutas de verdad no las toca.
 */
@Component
@Profile("local")
class SimuladorViajesDemo {

    private static final Logger log = LoggerFactory.getLogger(SimuladorViajesDemo.class);

    private static final Map<UUID, EnCursoDemo> ENVIOS = EN_CURSO.stream().filter(e -> e.etapa() == Etapa.EN_CAMINO)
            .collect(Collectors.toMap(SembradorDatosDemo::rutaEnCamino, Function.identity()));

    private final RutaRepositorio rutas;
    private final RegistrarPosicion registrarPosicion;
    private final Clock reloj;

    SimuladorViajesDemo(RutaRepositorio rutas, RegistrarPosicion registrarPosicion, Clock reloj) {
        this.rutas = rutas;
        this.registrarPosicion = registrarPosicion;
        this.reloj = reloj;
    }

    @Scheduled(fixedDelayString = "${donatrack.demo.simulador-ms:10000}", initialDelayString = "${donatrack.demo.simulador-inicio-ms:20000}")
    void tick() {
        try {
            avanzar();
        } catch (RuntimeException e) {
            // Es decoración de la demo: un tropiezo no tiene que llenar el log ni frenar al resto.
            log.debug("El simulador de los camiones demo no pudo reportar: {}", e.getMessage());
        }
    }

    /** @return cuántos camiones reportaron una posición nueva. */
    int avanzar() {
        Instant ahora = reloj.instant();
        int reportes = 0;
        for (Ruta ruta : rutas.enEstados(List.of(EstadoRuta.EN_CURSO))) {
            EnCursoDemo envio = ENVIOS.get(ruta.id());
            if (envio == null || ruta.iniciadaEn() == null || ruta.paradas().isEmpty()) {
                continue;
            }
            ViajesDemo.Tramo tramo = tramo(ruta, envio);
            if (yaLlego(ruta, tramo)) {
                continue;
            }
            PosicionDemo p = ViajesDemo.posicionEn(tramo, ahora);
            if (registrarPosicion.ejecutar(ruta.id(), new Posicion(p.latitud(), p.longitud(), p.velocidadKmh(), ahora), Actor.SISTEMA)) {
                reportes++;
            }
        }
        return reportes;
    }

    /** Desde la sede de la ruta, salida cuando se inició, hasta su parada, llegada el 15/12. */
    private static ViajesDemo.Tramo tramo(Ruta ruta, EnCursoDemo envio) {
        Parada destino = ruta.paradas().get(ruta.paradas().size() - 1);
        return new ViajesDemo.Tramo(ruta.deposito().latitud(), ruta.deposito().longitud(),
                destino.destino().latitud(), destino.destino().longitud(), ruta.iniciadaEn(), envio.llegada());
    }

    private static boolean yaLlego(Ruta ruta, ViajesDemo.Tramo tramo) {
        Posicion ultima = ruta.ultimaPosicion();
        return ultima != null && ultima.latitud() == tramo.latDestino() && ultima.longitud() == tramo.lonDestino();
    }
}
