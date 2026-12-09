package ar.utn.donatrack.donaciones.compartido.infrastructure.outbox;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code donatrack_outbox_mensajes{estado}}: los PENDIENTE que crecen muestran que el broker (o el
 * destino) no está recibiendo; los FALLIDO son rechazos de negocio que alguien tiene que mirar.
 * Prometheus lo consulta cada 10 s: es un count sobre un índice por estado.
 */
@Component
class MetricasOutbox implements MeterBinder {

    private final BandejaSalida bandeja;

    MetricasOutbox(BandejaSalida bandeja) {
        this.bandeja = bandeja;
    }

    @Override
    public void bindTo(MeterRegistry registro) {
        for (EstadoMensaje estado : List.of(EstadoMensaje.PENDIENTE, EstadoMensaje.FALLIDO)) {
            Gauge.builder("donatrack.outbox.mensajes", bandeja, b -> b.contar(estado))
                    .tag("estado", estado.name())
                    .description("Mensajes del outbox por estado")
                    .register(registro);
        }
    }
}
