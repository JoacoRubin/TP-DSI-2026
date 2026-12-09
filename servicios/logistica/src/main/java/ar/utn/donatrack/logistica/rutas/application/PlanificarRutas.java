package ar.utn.donatrack.logistica.rutas.application;

import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import ar.utn.donatrack.contratos.errores.ServicioNoDisponibleException;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EntregaRepositorio;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;
import ar.utn.donatrack.logistica.flota.domain.Camion;
import ar.utn.donatrack.logistica.flota.domain.CamionRepositorio;
import ar.utn.donatrack.logistica.rutas.domain.Lotes;
import ar.utn.donatrack.logistica.rutas.domain.SolicitudPlanificacion;
import ar.utn.donatrack.logistica.rutas.domain.SolicitudPlanificacionRepositorio;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Envía las entregas pendientes al planificador externo, en lotes de 100 (restricción del
 * proveedor). Cada depósito se planifica por separado: sus rutas arrancan en su ubicación y sólo
 * usan sus camiones. Las rutas resultantes llegan luego por callback.
 */
public class PlanificarRutas {

    /**
     * Cuánto se espera la respuesta del planificador (el simulado contesta en ~2 s). Pasado el plazo, la solicitud
     * vence y sus entregas vuelven a la cola: sin esto quedaban "En planificación" para siempre si el callback se perdía.
     */
    public static final Duration PLAZO_RESPUESTA = Duration.ofMinutes(2);

    /** Lotes que salieron y lotes que el planificador no recibió (esos volvieron a la cola). */
    public record Resultado(int enviados, int fallidos) {
    }

    private final EntregaRepositorio entregas;
    private final CamionRepositorio camiones;
    private final SolicitudPlanificacionRepositorio solicitudes;
    private final PlanificadorRutas planificador;
    private final Clock reloj;

    public PlanificarRutas(EntregaRepositorio entregas, CamionRepositorio camiones,
                           SolicitudPlanificacionRepositorio solicitudes, PlanificadorRutas planificador,
                           Clock reloj) {
        this.entregas = entregas;
        this.camiones = camiones;
        this.solicitudes = solicitudes;
        this.planificador = planificador;
        this.reloj = reloj;
    }

    /**
     * Un depósito con entregas pero sin camiones activos no se planifica: sus entregas quedan pendientes
     * hasta que se le asigne uno, sin frenar al otro depósito. Lo mismo si falla el envío de un lote: ese lote
     * vuelve a la cola y los demás se envían igual. Si no salió ninguno, el planificador está caído (503).
     */
    public Resultado ejecutar() {
        vencerSolicitudesSinRespuesta();
        List<Entrega> pendientes = entregas.enEstado(EstadoEntrega.PENDIENTE);
        if (pendientes.isEmpty()) {
            return new Resultado(0, 0);
        }
        List<Camion> flota = camiones.activos();
        if (flota.isEmpty()) {
            throw new ReglaDeNegocioException("No hay camiones activos para planificar rutas");
        }
        Map<Deposito, List<Entrega>> porDeposito = new LinkedHashMap<>();
        pendientes.forEach(e -> porDeposito.computeIfAbsent(e.deposito(), d -> new ArrayList<>()).add(e));
        LocalDate fechaRutas = LocalDate.now(reloj).plusDays(1);
        int enviadas = 0;
        int fallidas = 0;
        RuntimeException ultimaFalla = null;
        for (Map.Entry<Deposito, List<Entrega>> grupo : porDeposito.entrySet()) {
            Deposito deposito = grupo.getKey();
            List<PlanificadorRutas.CamionDisponible> disponibles = flota.stream()
                    .filter(c -> c.deposito() == deposito)
                    .map(c -> new PlanificadorRutas.CamionDisponible(c.id(), c.patente(), c.cargaKg(), c.volumenM3()))
                    .toList();
            if (disponibles.isEmpty()) {
                continue;
            }
            PlanificadorRutas.Ubicacion origen = new PlanificadorRutas.Ubicacion(deposito.latitud(), deposito.longitud());
            for (List<Entrega> lote : Lotes.partir(grupo.getValue(), Lotes.MAXIMO_PLANIFICADOR)) {
                try {
                    enviar(lote, origen, disponibles, fechaRutas);
                    enviadas++;
                } catch (RuntimeException falla) {
                    fallidas++;
                    ultimaFalla = falla;
                }
            }
        }
        if (enviadas == 0 && fallidas > 0) {
            throw new ServicioNoDisponibleException(
                    "El planificador de rutas no respondió; las entregas siguen pendientes. Probá de nuevo en unos minutos.", ultimaFalla);
        }
        return new Resultado(enviadas, fallidas);
    }

    private void vencerSolicitudesSinRespuesta() {
        Instant ahora = reloj.instant();
        for (SolicitudPlanificacion s : solicitudes.enviadas()) {
            if (!s.sinRespuesta(ahora, PLAZO_RESPUESTA)) {
                continue;
            }
            List<Entrega> trabadas = entregas.buscarTodas(s.entregaIds()).stream()
                    .filter(e -> e.estado() == EstadoEntrega.EN_PLANIFICACION)
                    .toList();
            trabadas.forEach(e -> e.devolverAPendiente("El planificador no respondió a tiempo", ahora));
            entregas.guardarTodas(trabadas);
            s.fallar(ahora);
            solicitudes.guardar(s);
        }
    }

    private void enviar(List<Entrega> lote, PlanificadorRutas.Ubicacion origen,
                        List<PlanificadorRutas.CamionDisponible> disponibles, LocalDate fechaRutas) {
        Instant ahora = reloj.instant();
        SolicitudPlanificacion s = SolicitudPlanificacion.nueva(UUID.randomUUID(), fechaRutas,
                lote.stream().map(Entrega::id).toList(), ahora);
        lote.forEach(e -> e.enviarAPlanificar(ahora));
        solicitudes.guardar(s);
        entregas.guardarTodas(lote);
        try {
            planificador.solicitar(new PlanificadorRutas.Pedido(s.id(), origen, disponibles, lote.stream()
                    .map(e -> new PlanificadorRutas.EntregaAPlanificar(e.id(), e.entidadId(), e.destino().latitud(),
                            e.destino().longitud(), e.pesoKg(), e.volumenM3()))
                    .toList()));
        } catch (RuntimeException falla) {
            // Compensación: el lote vuelve a la cola y la solicitud queda registrada como fallida.
            lote.forEach(e -> e.devolverAPendiente("Planificador no disponible", reloj.instant()));
            entregas.guardarTodas(lote);
            s.fallar(reloj.instant());
            solicitudes.guardar(s);
            throw falla;
        }
    }
}
