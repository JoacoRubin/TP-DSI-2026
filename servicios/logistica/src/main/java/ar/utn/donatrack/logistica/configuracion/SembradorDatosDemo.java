package ar.utn.donatrack.logistica.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo.DonacionDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.DonanteDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.demo.ViajesDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EntidadDemo;
import ar.utn.donatrack.logistica.compartido.infrastructure.AlmacenFotos;
import ar.utn.donatrack.logistica.entregas.domain.DetalleDonacion;
import ar.utn.donatrack.logistica.entregas.domain.Destino;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EntregaRepositorio;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;
import ar.utn.donatrack.logistica.entregas.domain.RegistroEstado;
import ar.utn.donatrack.logistica.flota.domain.Camion;
import ar.utn.donatrack.logistica.flota.domain.CamionRepositorio;
import ar.utn.donatrack.logistica.rutas.domain.EstadoRuta;
import ar.utn.donatrack.logistica.rutas.domain.Parada;
import ar.utn.donatrack.logistica.rutas.domain.Posicion;
import ar.utn.donatrack.logistica.rutas.domain.Ruta;
import ar.utn.donatrack.logistica.rutas.domain.RutaRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static ar.utn.donatrack.contratos.demo.DatosDemo.*;

/**
 * Flota demo, entregas históricas (coinciden con las donaciones históricas de Donaciones) y las entregas y
 * rutas de las donaciones "en curso" ({@code DatosDemo.EN_CURSO}), entre ellas el camión en camino.
 */
@Component
@Profile("local")
class SembradorDatosDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SembradorDatosDemo.class);
    private final CamionRepositorio camiones;
    private final EntregaRepositorio entregas;
    private final RutaRepositorio rutas;
    private final AlmacenFotos fotos;
    private final Clock reloj;

    SembradorDatosDemo(CamionRepositorio camiones, EntregaRepositorio entregas, RutaRepositorio rutas,
                       AlmacenFotos fotos, Clock reloj) {
        this.camiones = camiones;
        this.entregas = entregas;
        this.rutas = rutas;
        this.fotos = fotos;
        this.reloj = reloj;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (camiones.buscar(CAMION_1).isPresent()) {
            return;
        }
        flota().forEach(camiones::guardar);

        // Una entrega por cada donación entregada de la historia compartida (mismos ids que Donaciones).
        List<DonacionDemo> entregadas = HISTORIA.stream().filter(DonacionDemo::entregada).toList();
        for (int i = 0; i < entregadas.size(); i++) {
            DonacionDemo d = entregadas.get(i);
            String foto = fotos.guardarFotoDemo("demo-" + d.id(), d.subcategoria(), COLORES[i % COLORES.length]);
            entregas.guardar(historica(d, foto));
        }
        EnCurso enCurso = enCurso(reloj);
        enCurso.entregas().forEach(entregas::guardar);
        enCurso.rutas().forEach(rutas::guardar);
        log.info("Datos demo de logística: {} camiones, {} entregas históricas, {} en curso y {} rutas",
                flota().size(), entregadas.size(), enCurso.entregas().size(), enCurso.rutas().size());
    }

    /** Entregas y rutas de las donaciones quietas en cada etapa del circuito. */
    record EnCurso(List<Entrega> entregas, List<Ruta> rutas) {
    }

    /**
     * Los dos camiones de siempre, disponibles, y los que están de viaje hasta el 15/12, dados de baja para que el
     * planificador no los tome: en Medrano la demo de Ana tiene que caer en el camión 1.
     */
    static List<Camion> flota() {
        List<Camion> flota = new ArrayList<>(List.of(
                Camion.registrar(CAMION_1, CAMION_1_PATENTE, 18, 3.2, 3500, depositoDelCamion(CAMION_1)),
                Camion.registrar(CAMION_2, CAMION_2_PATENTE, 30, 3.8, 7000, depositoDelCamion(CAMION_2))));
        for (CamionDemo c : CAMIONES_DE_VIAJE) {
            Camion camion = Camion.registrar(c.id(), c.patente(), 24, 3.5, 5000, c.deposito());
            camion.darDeBaja();
            flota.add(camion);
        }
        return List.copyOf(flota);
    }

    /** La ruta en curso de un envío en camino: una por camión (la mueve {@link SimuladorViajesDemo}). */
    static UUID rutaEnCamino(EnCursoDemo e) {
        return UUID.nameUUIDFromBytes(("ruta-demo-en-camino-" + e.donacion().id()).getBytes());
    }

    static EnCurso enCurso(Clock reloj) {
        Instant ahora = reloj.instant();
        LocalDate hoy = LocalDate.now(reloj);
        UUID rutaPlanificada = UUID.nameUUIDFromBytes("ruta-demo-planificada".getBytes());
        UUID rutaFinalizada = UUID.nameUUIDFromBytes("ruta-demo-no-recibida".getBytes());
        List<Entrega> lista = new ArrayList<>();
        List<Ruta> rutasDemo = new ArrayList<>();
        for (EnCursoDemo e : EN_CURSO) {
            DonacionDemo d = e.donacion();
            Instant asignada = d.registradaEn(reloj).plus(Duration.ofHours(4));
            Instant planificada = d.registradaEn(reloj).plus(Duration.ofHours(20));
            Instant salida = e.etapa() == Etapa.EN_CAMINO ? e.salida(reloj)
                    : d.registradaEn(reloj).plus(Duration.ofDays(1));
            if (!planificada.isBefore(salida)) {
                planificada = salida.minus(Duration.ofHours(1));
            }
            List<RegistroEstado> historial = new ArrayList<>(List.of(
                    new RegistroEstado(EstadoEntrega.PENDIENTE, asignada, "Asignación recibida de Donaciones")));
            UUID ruta = null;
            String motivo = null;
            switch (e.etapa()) {
                case ASIGNADA -> { }
                case CANCELADA -> historial.add(new RegistroEstado(EstadoEntrega.CANCELADA,
                        asignada.plus(Duration.ofHours(3)), "La donación volvió al depósito"));
                case PLANIFICADA, EN_CAMINO, NO_RECIBIDA -> {
                    historial.add(new RegistroEstado(EstadoEntrega.EN_PLANIFICACION, planificada.minusSeconds(5), null));
                    historial.add(new RegistroEstado(EstadoEntrega.PLANIFICADA, planificada, null));
                    ruta = e.etapa() == Etapa.PLANIFICADA ? rutaPlanificada
                            : e.etapa() == Etapa.EN_CAMINO ? rutaEnCamino(e) : rutaFinalizada;
                    if (e.etapa() != Etapa.PLANIFICADA) {
                        historial.add(new RegistroEstado(EstadoEntrega.EN_TRASLADO, salida, null));
                    }
                    if (e.etapa() == Etapa.NO_RECIBIDA) {
                        motivo = "La entidad estaba cerrada al llegar el camión";
                        historial.add(new RegistroEstado(EstadoEntrega.NO_RECIBIDA, salida.plus(Duration.ofHours(2)), motivo));
                    }
                }
            }
            boolean conCamion = ruta != null;
            Entrega entrega = new Entrega(UUID.nameUUIDFromBytes(("entrega-" + d.id()).getBytes()), d.id(), d.donanteId(),
                    NOMBRES_DONANTES.get(d.donanteId()), e.destino(), DESTINOS.get(e.destino()), e.deposito(),
                    new DetalleDonacion(d.titulo(), d.subcategoria(), d.cantidad(), d.unidad()),
                    d.cantidad() * 0.5, d.cantidad() * 0.01, EstadoEntrega.valueOf(e.etapa().estadoEntrega()), ruta,
                    conCamion ? e.camion() : null, conCamion ? e.patente() : null, List.of(), motivo, null, asignada,
                    historial);
            lista.add(entrega);
            if (ruta == null) {
                continue;
            }
            Parada.EntregaEnRuta enRuta = new Parada.EntregaEnRuta(entrega.id(), d.id(), d.donanteId(), d.titulo());
            List<Parada> paradas = List.of(new Parada(1, e.destino(), DESTINOS.get(e.destino()), List.of(enRuta)));
            switch (e.etapa()) {
                case PLANIFICADA -> rutasDemo.add(new Ruta(rutaPlanificada, hoy.plusDays(1), e.camion(), e.patente(),
                        paradas, EstadoRuta.PLANIFICADA, null, null, null, List.of(), planificada, e.deposito()));
                case EN_CAMINO -> {
                    List<Posicion> recorrido = ViajesDemo.recorrido(e.tramo(reloj), ahora).stream()
                            .map(p -> new Posicion(p.latitud(), p.longitud(), p.velocidadKmh(), p.registradaEn())).toList();
                    Ruta enCamino = new Ruta(rutaEnCamino(e), LocalDate.ofInstant(salida, reloj.getZone()), e.camion(),
                            e.patente(), paradas, EstadoRuta.EN_CURSO, salida, null, recorrido.get(recorrido.size() - 1),
                            recorrido, planificada, e.deposito());
                    enCamino.estimarLlegada(e.llegada());
                    rutasDemo.add(enCamino);
                }
                case NO_RECIBIDA -> rutasDemo.add(new Ruta(rutaFinalizada, LocalDate.ofInstant(salida, reloj.getZone()),
                        e.camion(), e.patente(), paradas, EstadoRuta.FINALIZADA, salida, salida.plus(Duration.ofHours(3)),
                        null, List.of(), planificada, e.deposito()));
                default -> { }
            }
        }
        return new EnCurso(List.copyOf(lista), List.copyOf(rutasDemo));
    }

    private static final String[] COLORES = {"#0b4a8b", "#083766", "#1c2430", "#3d5a80"}; // paleta de la app: azul cartel y grafito

    private static final Map<UUID, Destino> DESTINOS = ENTIDADES.stream().collect(Collectors.toMap(EntidadDemo::id,
            e -> new Destino(e.razonSocial(), e.direccion(), e.latitud(), e.longitud())));

    private static final Map<UUID, String> NOMBRES_DONANTES = DONANTES.stream()
            .collect(Collectors.toMap(DonanteDemo::id, DonanteDemo::nombreCompleto));

    private Entrega historica(DonacionDemo d, String foto) {
        Instant entregada = d.entregadaEn(reloj);
        return new Entrega(UUID.nameUUIDFromBytes(("entrega-" + d.id()).getBytes()), d.id(), d.donanteId(),
                NOMBRES_DONANTES.get(d.donanteId()), d.entregadaA(), DESTINOS.get(d.entregadaA()), d.deposito(),
                new DetalleDonacion(d.titulo(), d.subcategoria(), d.cantidad(), d.unidad()),
                20, 0.4, EstadoEntrega.ENTREGADA, null, d.camion(), d.patente(),
                List.of(foto), null, entregada, entregada.minus(Duration.ofDays(2)),
                List.of(new RegistroEstado(EstadoEntrega.ENTREGADA, entregada, "Recepción confirmada")));
    }
}
