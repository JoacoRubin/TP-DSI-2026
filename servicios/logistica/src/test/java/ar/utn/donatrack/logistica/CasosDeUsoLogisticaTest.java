package ar.utn.donatrack.logistica;

import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException;
import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import ar.utn.donatrack.contratos.eventos.EventosLogistica;
import ar.utn.donatrack.logistica.compartido.application.Actor;
import ar.utn.donatrack.logistica.compartido.application.PublicadorEventos;
import ar.utn.donatrack.logistica.entregas.application.CierreDeRuta;
import ar.utn.donatrack.logistica.entregas.application.ConfirmarRecepcion;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EntregaRepositorio;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;
import ar.utn.donatrack.logistica.flota.application.GestionarFlota;
import ar.utn.donatrack.logistica.flota.domain.Camion;
import ar.utn.donatrack.logistica.flota.domain.CamionRepositorio;
import ar.utn.donatrack.logistica.rutas.application.IniciarRuta;
import ar.utn.donatrack.logistica.rutas.application.PlanificadorRutas;
import ar.utn.donatrack.logistica.rutas.application.PlanificarRutas;
import ar.utn.donatrack.logistica.rutas.application.RegistrarResultadoPlanificacion;
import ar.utn.donatrack.logistica.rutas.domain.EstadoRuta;
import ar.utn.donatrack.logistica.rutas.domain.Ruta;
import ar.utn.donatrack.logistica.rutas.domain.RutaRepositorio;
import ar.utn.donatrack.logistica.rutas.domain.SolicitudPlanificacion;
import ar.utn.donatrack.logistica.rutas.domain.SolicitudPlanificacionRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ar.utn.donatrack.logistica.DominioLogisticaTest.AHORA;
import static ar.utn.donatrack.logistica.DominioLogisticaTest.entrega;
import static ar.utn.donatrack.logistica.DominioLogisticaTest.entregaDesde;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CasosDeUsoLogisticaTest {

    private final Clock reloj = Clock.fixed(AHORA, ZoneOffset.UTC);
    private final Entregas entregas = new Entregas();
    private final Camiones camiones = new Camiones();
    private final Rutas rutas = new Rutas();
    private final Solicitudes solicitudes = new Solicitudes();
    private final Eventos eventos = new Eventos();
    private final List<PlanificadorRutas.Pedido> pedidos = new ArrayList<>();
    private Camion camion;

    @BeforeEach
    void preparar() {
        camion = Camion.registrar(UUID.randomUUID(), "AE123BC", 20, 3, 3500);
        camiones.guardar(camion);
    }

    private PlanificarRutas planificar() {
        return new PlanificarRutas(entregas, camiones, solicitudes, pedidos::add, reloj);
    }

    private RegistrarResultadoPlanificacion callback() {
        return new RegistrarResultadoPlanificacion(solicitudes, entregas, camiones, rutas, eventos, reloj);
    }

    /** Auditoría H-09: el chofer recibía 400 "Invalid UUID string: AE123BC" (su referencia es la patente). */
    @Test
    void unChoferNoTieneSeguimientoYSeLeDiceSinFiltrarErroresInternos() {
        var consultas = new ar.utn.donatrack.logistica.rutas.application.ConsultasLogistica(rutas, entregas, solicitudes, reloj);

        assertThatThrownBy(() -> consultas.seguimiento(new Actor("chofer", "CHOFER", "AE123BC")))
                .isInstanceOf(ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException.class)
                .hasMessage("Sin acceso al seguimiento");
    }

    @Test
    void planificar250EntregasGeneraTresLotesRespetandoElMaximoDe100() {
        IntStream.range(0, 250).forEach(i -> entregas.guardar(entrega(UUID.randomUUID())));

        assertThat(planificar().ejecutar().enviados()).isEqualTo(3);

        assertThat(pedidos).extracting(p -> p.entregas().size()).containsExactly(100, 100, 50);
        assertThat(entregas.datos.values()).allSatisfy(e -> assertThat(e.estado()).isEqualTo(EstadoEntrega.EN_PLANIFICACION));
        assertThat(planificar().ejecutar().enviados()).as("no reenvía lo que ya está en planificación").isZero();
    }

    @Test
    void cadaDepositoSePlanificaDesdeSuUbicacionYConSusCamiones() {
        Camion deMozart = Camion.registrar(UUID.randomUUID(), "AC456DE", 20, 3, 3500, Deposito.MOZART);
        camiones.guardar(deMozart);
        Entrega medrano = entregaDesde(Deposito.MEDRANO);
        Entrega mozart = entregaDesde(Deposito.MOZART);
        entregas.guardar(medrano);
        entregas.guardar(mozart);

        assertThat(planificar().ejecutar().enviados()).isEqualTo(2);

        PlanificadorRutas.Pedido desdeMedrano = pedidoCon(medrano);
        PlanificadorRutas.Pedido desdeMozart = pedidoCon(mozart);
        assertThat(desdeMedrano.deposito()).isEqualTo(new PlanificadorRutas.Ubicacion(Deposito.MEDRANO.latitud(), Deposito.MEDRANO.longitud()));
        assertThat(desdeMedrano.camiones()).extracting(PlanificadorRutas.CamionDisponible::id).containsExactly(camion.id());
        assertThat(desdeMedrano.entregas()).extracting(PlanificadorRutas.EntregaAPlanificar::id).containsExactly(medrano.id());
        assertThat(desdeMozart.deposito()).isEqualTo(new PlanificadorRutas.Ubicacion(Deposito.MOZART.latitud(), Deposito.MOZART.longitud()));
        assertThat(desdeMozart.camiones()).extracting(PlanificadorRutas.CamionDisponible::id).containsExactly(deMozart.id());
    }

    /** Auditoría H10: si fallaba el envío del lote de Medrano, el de Mozart ni se intentaba en esa corrida. */
    @Test
    void siFallaElLoteDeUnDepositoElDelOtroSeEnviaIgual() {
        Camion deMozart = Camion.registrar(UUID.randomUUID(), "AC456DE", 20, 3, 3500, Deposito.MOZART);
        camiones.guardar(deMozart);
        Entrega medrano = entregaDesde(Deposito.MEDRANO);
        Entrega mozart = entregaDesde(Deposito.MOZART);
        entregas.guardar(medrano);
        entregas.guardar(mozart);
        PlanificadorRutas.Ubicacion desdeMedrano = new PlanificadorRutas.Ubicacion(Deposito.MEDRANO.latitud(), Deposito.MEDRANO.longitud());
        PlanificarRutas conFallaEnMedrano = new PlanificarRutas(entregas, camiones, solicitudes, p -> {
            if (p.deposito().equals(desdeMedrano)) throw new IllegalStateException("timeout");
            pedidos.add(p);
        }, reloj);

        PlanificarRutas.Resultado r = conFallaEnMedrano.ejecutar();

        assertThat(r.enviados()).isEqualTo(1);
        assertThat(r.fallidos()).isEqualTo(1);
        assertThat(medrano.estado()).as("vuelve a la cola").isEqualTo(EstadoEntrega.PENDIENTE);
        assertThat(mozart.estado()).isEqualTo(EstadoEntrega.EN_PLANIFICACION);
    }

    @Test
    void laFlotaRegistraCadaCamionEnSuDepositoYPermiteMudarlo() {
        GestionarFlota flota = new GestionarFlota(camiones);

        Camion nuevo = flota.registrar("AD789EF", 20, 3, 3500, Deposito.MOZART);
        assertThat(nuevo.deposito()).isEqualTo(Deposito.MOZART);

        flota.actualizar(nuevo.id(), "AD789EF", 20, 3, 3500, true, Deposito.MEDRANO);
        assertThat(camiones.buscar(nuevo.id())).get().extracting(Camion::deposito).isEqualTo(Deposito.MEDRANO);
    }

    /** Auditoría B-06: un PUT sin "activo" reactivaba un camión dado de baja, y otra patente se ignoraba en silencio. */
    @Test
    void actualizarUnCamionNoLoReactivaSinPedirloNiLeCambiaLaPatente() {
        GestionarFlota flota = new GestionarFlota(camiones);
        Camion c = flota.registrar("AD789EF", 20, 3, 3500, Deposito.MOZART);
        flota.actualizar(c.id(), "AD789EF", 20, 3, 3500, false, null);

        flota.actualizar(c.id(), "AD789EF", 25, 3, 3500, null, null);

        assertThat(camiones.buscar(c.id())).get().extracting(Camion::activo).isEqualTo(false);
        assertThatThrownBy(() -> flota.actualizar(c.id(), "ZZ999ZZ", 25, 3, 3500, null, null))
                .isInstanceOf(ReglaDeNegocioException.class).hasMessageContaining("patente");
    }

    @Test
    void unDepositoSinCamionesDejaSusEntregasEnEsperaYElOtroSePlanificaIgual() {
        Entrega medrano = entregaDesde(Deposito.MEDRANO);
        Entrega mozart = entregaDesde(Deposito.MOZART); // en el Campus no hay ningún camión
        entregas.guardar(medrano);
        entregas.guardar(mozart);

        assertThat(planificar().ejecutar().enviados()).isEqualTo(1);

        assertThat(medrano.estado()).isEqualTo(EstadoEntrega.EN_PLANIFICACION);
        assertThat(mozart.estado()).as("espera a que el depósito tenga un camión").isEqualTo(EstadoEntrega.PENDIENTE);
    }

    private PlanificarRutas planificarA(java.time.Duration despues) {
        return new PlanificarRutas(entregas, camiones, solicitudes, pedidos::add, Clock.fixed(AHORA.plus(despues), ZoneOffset.UTC));
    }

    /** Auditoría: si el callback del planificador no llegaba, las entregas quedaban "En planificación" para siempre. */
    @Test
    void unaSolicitudSinRespuestaVenceYSusEntregasSeVuelvenAPlanificar() {
        Entrega e = entrega(UUID.randomUUID());
        entregas.guardar(e);
        planificar().ejecutar();
        UUID primera = pedidos.get(0).solicitudId();

        assertThat(planificarA(PlanificarRutas.PLAZO_RESPUESTA.plusSeconds(1)).ejecutar().enviados()).isEqualTo(1);

        assertThat(solicitudes.buscar(primera)).get().extracting(SolicitudPlanificacion::estado)
                .isEqualTo(SolicitudPlanificacion.Estado.FALLIDA);
        assertThat(pedidos).hasSize(2);
        assertThat(pedidos.get(1).entregas()).extracting(PlanificadorRutas.EntregaAPlanificar::id).containsExactly(e.id());
        assertThat(e.estado()).isEqualTo(EstadoEntrega.EN_PLANIFICACION);

        assertThat(callback().ejecutar(new RegistrarResultadoPlanificacion.Resultado(primera, List.of(), List.of(e.id()))))
                .as("la respuesta tardía de la solicitud vencida se ignora").isEmpty();
        assertThat(e.estado()).isEqualTo(EstadoEntrega.EN_PLANIFICACION);
    }

    @Test
    void mientrasElPlanificadorEstaEnPlazoNoSeReenvia() {
        entregas.guardar(entrega(UUID.randomUUID()));
        planificar().ejecutar();

        assertThat(planificarA(PlanificarRutas.PLAZO_RESPUESTA.minusSeconds(1)).ejecutar().enviados()).isZero();
        assertThat(pedidos).hasSize(1);
    }

    private PlanificadorRutas.Pedido pedidoCon(Entrega e) {
        return pedidos.stream().filter(p -> p.entregas().stream().anyMatch(x -> x.id().equals(e.id())))
                .findFirst().orElseThrow();
    }

    @Test
    void elCallbackCreaRutasYDevuelveAPendienteLasNoAsignadas() {
        Entrega a = entrega(UUID.randomUUID());
        Entrega b = entrega(UUID.randomUUID());
        entregas.guardar(a);
        entregas.guardar(b);
        planificar().ejecutar();
        UUID solicitudId = pedidos.get(0).solicitudId();

        List<Ruta> generadas = callback().ejecutar(new RegistrarResultadoPlanificacion.Resultado(solicitudId,
                List.of(new RegistrarResultadoPlanificacion.RutaPropuesta(camion.id(),
                        List.of(new RegistrarResultadoPlanificacion.ParadaPropuesta(1, List.of(a.id()))))),
                List.of(b.id())));

        assertThat(generadas).hasSize(1);
        assertThat(a.estado()).isEqualTo(EstadoEntrega.PLANIFICADA);
        assertThat(b.estado()).isEqualTo(EstadoEntrega.PENDIENTE);
        assertThat(eventos.publicados).singleElement().isInstanceOf(EventosLogistica.EntregaPlanificada.class);
        assertThat(solicitudes.datos.get(solicitudId).sinAsignar()).isEqualTo(1);

        assertThat(callback().ejecutar(new RegistrarResultadoPlanificacion.Resultado(solicitudId, List.of(), List.of())))
                .as("callback repetido es idempotente").isEmpty();
    }

    @Test
    void siFallaGuardarLasEntregasNoSeAnunciaNingunaPlanificacion() {
        Entrega a = entrega(UUID.randomUUID());
        entregas.guardar(a);
        planificar().ejecutar();
        UUID solicitudId = pedidos.get(0).solicitudId();
        entregas.caida = true;

        assertThatThrownBy(() -> callback().ejecutar(new RegistrarResultadoPlanificacion.Resultado(solicitudId,
                List.of(new RegistrarResultadoPlanificacion.RutaPropuesta(camion.id(),
                        List.of(new RegistrarResultadoPlanificacion.ParadaPropuesta(1, List.of(a.id()))))),
                List.of()))).isInstanceOf(IllegalStateException.class);

        assertThat(eventos.publicados).as("Donaciones no debe enterarse de algo que Logística no guardó").isEmpty();
        assertThat(solicitudes.datos.get(solicitudId).pendiente()).as("el callback se puede reintentar").isTrue();
    }

    private Ruta rutaPlanificada(Entrega e) {
        entregas.guardar(e);
        planificar().ejecutar();
        return callback().ejecutar(new RegistrarResultadoPlanificacion.Resultado(pedidos.get(pedidos.size() - 1).solicitudId(),
                List.of(new RegistrarResultadoPlanificacion.RutaPropuesta(camion.id(),
                        List.of(new RegistrarResultadoPlanificacion.ParadaPropuesta(1, List.of(e.id()))))), List.of())).get(0);
    }

    @Test
    void soloElChoferDelCamionPuedeIniciarLaRutaYSeNotificanLasDonaciones() {
        Entrega e = entrega(UUID.randomUUID());
        Ruta ruta = rutaPlanificada(e);
        IniciarRuta iniciar = new IniciarRuta(rutas, entregas, eventos, "http://front/seguimiento", reloj);

        assertThatThrownBy(() -> iniciar.ejecutar(ruta.id(), new Actor("otro", "CHOFER", "ZZ999ZZ"), true))
                .isInstanceOf(OperacionNoPermitidaException.class);

        iniciar.ejecutar(ruta.id(), new Actor("chofer", "CHOFER", "AE123BC"), true);
        assertThat(ruta.estado()).isEqualTo(EstadoRuta.EN_CURSO);
        assertThat(e.estado()).isEqualTo(EstadoEntrega.EN_TRASLADO);
        assertThat(eventos.publicados).last().isInstanceOfSatisfying(EventosLogistica.RutaIniciada.class,
                ev -> assertThat(ev.donacionIds()).containsExactly(e.donacionId()));
    }

    /**
     * Informe de pruebas (problema 9): una ruta planificada para mañana se iniciaba hoy sin aviso. Decisión del
     * equipo: se permite adelantarla, pero sólo con confirmación explícita del chofer.
     */
    @Test
    void unaRutaDeMananaSoloSeIniciaHoyConElAdelantoConfirmado() {
        Entrega e = entrega(UUID.randomUUID());
        Ruta ruta = rutaPlanificada(e); // el planificador arma la ruta del día siguiente
        assertThat(ruta.fecha()).isAfter(java.time.LocalDate.now(reloj));
        IniciarRuta iniciar = new IniciarRuta(rutas, entregas, eventos, "url", reloj);
        Actor chofer = new Actor("chofer", "CHOFER", "AE123BC");

        assertThatThrownBy(() -> iniciar.ejecutar(ruta.id(), chofer, false))
                .isInstanceOf(ReglaDeNegocioException.class).hasMessageContaining("confirm");
        assertThat(ruta.estado()).isEqualTo(EstadoRuta.PLANIFICADA);
        assertThat(e.estado()).isEqualTo(EstadoEntrega.PLANIFICADA);

        iniciar.ejecutar(ruta.id(), chofer, true);
        assertThat(ruta.estado()).isEqualTo(EstadoRuta.EN_CURSO);
        assertThat(e.estado()).isEqualTo(EstadoEntrega.EN_TRASLADO);
    }

    /** Auditoría H11: cinco confirmaciones simultáneas de la misma recepción → dos aceptadas y dos EntregaRealizada. */
    @Test
    void siOtraConfirmacionGanoLaCarreraEstaSeRechazaSinPublicarNada() {
        Entrega e = entrega(UUID.randomUUID());
        Ruta ruta = rutaPlanificada(e);
        new IniciarRuta(rutas, entregas, eventos, "url", reloj).ejecutar(ruta.id(), Actor.SISTEMA, true);
        ConfirmarRecepcion confirmar = new ConfirmarRecepcion(entregas, new CierreDeRuta(entregas, rutas), eventos, reloj);
        int publicadosAntes = eventos.publicados.size();
        entregas.otroLaCambio = true;

        assertThatThrownBy(() -> confirmar.ejecutar(e.id(), List.of(), new Actor("escuela", "BENEFICIARIA", e.entidadId().toString())))
                .isInstanceOf(ReglaDeNegocioException.class).hasMessageContaining("ya");
        assertThat(eventos.publicados).hasSize(publicadosAntes);
    }

    @Test
    void laEntidadConfirmaRecepcionYLaRutaSeFinalizaAlCompletarse() {
        Entrega e = entrega(UUID.randomUUID());
        Ruta ruta = rutaPlanificada(e);
        new IniciarRuta(rutas, entregas, eventos, "url", reloj).ejecutar(ruta.id(), Actor.SISTEMA, true);
        ConfirmarRecepcion confirmar = new ConfirmarRecepcion(entregas, new CierreDeRuta(entregas, rutas), eventos, reloj);

        assertThatThrownBy(() -> confirmar.ejecutar(e.id(), List.of(), new Actor("x", "BENEFICIARIA", UUID.randomUUID().toString())))
                .isInstanceOf(OperacionNoPermitidaException.class);

        confirmar.ejecutar(e.id(), List.of("/api/fotos/1.jpg"), new Actor("escuela", "BENEFICIARIA", e.entidadId().toString()));

        assertThat(e.estado()).isEqualTo(EstadoEntrega.ENTREGADA);
        assertThat(ruta.estado()).isEqualTo(EstadoRuta.FINALIZADA);
        assertThat(eventos.publicados).last().isInstanceOfSatisfying(EventosLogistica.EntregaRealizada.class,
                ev -> assertThat(ev.patente()).isEqualTo("AE123BC"));
    }

    @Test
    void siElPlanificadorFallaElLoteVuelveAPendiente() {
        Entrega e = entrega(UUID.randomUUID());
        entregas.guardar(e);
        PlanificarRutas conFalla = new PlanificarRutas(entregas, camiones, solicitudes,
                p -> { throw new IllegalStateException("timeout"); }, reloj);

        assertThatThrownBy(conFalla::ejecutar)
                .isInstanceOf(ar.utn.donatrack.contratos.errores.ServicioNoDisponibleException.class)
                .hasMessageContaining("planificador");
        assertThat(e.estado()).isEqualTo(EstadoEntrega.PENDIENTE);
        assertThat(solicitudes.datos.values()).singleElement()
                .extracting(SolicitudPlanificacion::estado).isEqualTo(SolicitudPlanificacion.Estado.FALLIDA);
    }

    // ------------------------------------------------------------------ fakes

    static class Entregas implements EntregaRepositorio {
        final Map<UUID, Entrega> datos = new LinkedHashMap<>();
        public Optional<Entrega> buscar(UUID id) { return Optional.ofNullable(datos.get(id)); }
        public Optional<Entrega> buscarPorDonacion(UUID id) { return datos.values().stream().filter(e -> e.donacionId().equals(id)).findFirst(); }
        public List<Entrega> buscarTodas(Collection<UUID> ids) { return ids.stream().map(datos::get).filter(Objects::nonNull).toList(); }
        public List<Entrega> enEstado(EstadoEntrega e) { return datos.values().stream().filter(x -> x.estado() == e).toList(); }
        public List<Entrega> deRuta(UUID r) { return datos.values().stream().filter(x -> r.equals(x.rutaId())).toList(); }
        public List<Entrega> filtrar(EstadoEntrega e, UUID en, UUID d) { return List.copyOf(datos.values()); }
        public List<Entrega> entregadasDesde(Instant desde, int l) { return List.of(); }
        public void guardar(Entrega e) { datos.put(e.id(), e); }
        /** Simula que otro pedido cambió la entrega entre la lectura y el guardado. */
        boolean otroLaCambio;
        public boolean guardarSiSigueEn(Entrega e, EstadoEntrega leida) {
            if (otroLaCambio) return false;
            guardar(e);
            return true;
        }
        boolean caida;
        public void guardarTodas(Collection<Entrega> es) {
            if (caida) throw new IllegalStateException("Mongo no disponible");
            es.forEach(this::guardar);
        }
        public ar.utn.donatrack.logistica.entregas.domain.Pagina<Entrega> buscar(ar.utn.donatrack.logistica.entregas.domain.FiltroEntregas f, int n, int t) {
            List<Entrega> todas = datos.values().stream().filter(e -> f.estados().isEmpty() || f.estados().contains(e.estado())).toList();
            return new ar.utn.donatrack.logistica.entregas.domain.Pagina<>(todas.stream().skip((long) n * t).limit(t).toList(), todas.size(), n, t);
        }
        public List<Entrega> deDonaciones(Collection<UUID> ids) { return datos.values().stream().filter(e -> ids.contains(e.donacionId())).toList(); }
        public ar.utn.donatrack.logistica.entregas.domain.ResumenEntregas resumenEntregadasDesde(Instant desde) { return new ar.utn.donatrack.logistica.entregas.domain.ResumenEntregas(0, 0); }
        public synchronized Entrega registrarSiNoHayActiva(Entrega nueva) {
            return datos.values().stream()
                    .filter(e -> e.donacionId().equals(nueva.donacionId()) && e.estado() != EstadoEntrega.CANCELADA)
                    .findFirst().orElseGet(() -> { guardar(nueva); return nueva; });
        }
    }

    static class Camiones implements CamionRepositorio {
        final Map<UUID, Camion> datos = new LinkedHashMap<>();
        public Optional<Camion> buscar(UUID id) { return Optional.ofNullable(datos.get(id)); }
        public Optional<Camion> buscarPorPatente(String p) { return datos.values().stream().filter(c -> c.patente().equals(p)).findFirst(); }
        public List<Camion> todos() { return List.copyOf(datos.values()); }
        public List<Camion> activos() { return datos.values().stream().filter(Camion::activo).toList(); }
        public void guardar(Camion c) { datos.put(c.id(), c); }
    }

    static class Rutas implements RutaRepositorio {
        final Map<UUID, Ruta> datos = new LinkedHashMap<>();
        public Optional<Ruta> buscar(UUID id) { return Optional.ofNullable(datos.get(id)); }
        public void guardar(Ruta r) { datos.put(r.id(), r); }
        public void guardarPosicion(Ruta r) { datos.put(r.id(), r); }
        public List<Ruta> enEstados(List<EstadoRuta> es) { return datos.values().stream().filter(r -> es.contains(r.estado())).toList(); }
        public List<Ruta> activasDeDonante(UUID d) { return datos.values().stream().filter(r -> r.involucraDonante(d)).toList(); }
        public List<Ruta> activasDeEntidad(UUID e) { return datos.values().stream().filter(r -> r.involucraEntidad(e)).toList(); }
        public List<Ruta> dePatente(String p, List<EstadoRuta> es) { return List.copyOf(datos.values()); }
        public List<Ruta> recientes(int l) { return List.copyOf(datos.values()); }
    }

    static class Solicitudes implements SolicitudPlanificacionRepositorio {
        final Map<UUID, SolicitudPlanificacion> datos = new LinkedHashMap<>();
        public Optional<SolicitudPlanificacion> buscar(UUID id) { return Optional.ofNullable(datos.get(id)); }
        public void guardar(SolicitudPlanificacion s) { datos.put(s.id(), s); }
        public List<SolicitudPlanificacion> recientes(int l) { return List.copyOf(datos.values()); }
        public List<SolicitudPlanificacion> enviadas() { return datos.values().stream().filter(SolicitudPlanificacion::pendiente).toList(); }
    }

    static class Eventos implements PublicadorEventos {
        final List<Object> publicados = new ArrayList<>();
        public void publicar(EventosLogistica.EntregaPlanificada e) { publicados.add(e); }
        public void publicar(EventosLogistica.RutaIniciada e) { publicados.add(e); }
        public void publicar(EventosLogistica.EntregaRealizada e) { publicados.add(e); }
        public void publicar(EventosLogistica.EntregaNoSatisfactoria e) { publicados.add(e); }
        public void publicar(EventosLogistica.EntregaReprogramada e) { publicados.add(e); }
    }
}
