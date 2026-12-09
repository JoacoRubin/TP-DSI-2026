package ar.utn.donatrack.broker;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.apache.activemq.artemis.api.core.SimpleString;
import org.apache.activemq.artemis.core.server.ActiveMQServer;
import org.apache.activemq.artemis.core.server.Queue;

import java.util.function.Supplier;

/**
 * {@code donatrack_broker_dlq_mensajes}: mensajes que agotaron sus 5 entregas y quedaron en la DLQ.
 * No tiene consumidor a propósito (hay que mirar por qué fallaron), así que la alerta es la forma de enterarse.
 */
class ProfundidadDlq implements MeterBinder {

    static final SimpleString DLQ = SimpleString.of("DLQ");

    private final Supplier<ActiveMQServer> servidor;

    ProfundidadDlq(Supplier<ActiveMQServer> servidor) {
        this.servidor = servidor;
    }

    @Override
    public void bindTo(MeterRegistry registro) {
        Gauge.builder("donatrack.broker.dlq.mensajes", this, ProfundidadDlq::mensajes)
                .description("Mensajes en la Dead Letter Queue")
                .register(registro);
    }

    private double mensajes() {
        Queue dlq = servidor.get().locateQueue(DLQ);
        return dlq == null ? 0 : dlq.getMessageCount();
    }
}
