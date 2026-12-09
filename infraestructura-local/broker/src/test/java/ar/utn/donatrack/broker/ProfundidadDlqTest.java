package ar.utn.donatrack.broker;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.activemq.artemis.api.core.SimpleString;
import org.apache.activemq.artemis.core.server.ActiveMQServer;
import org.apache.activemq.artemis.core.server.Queue;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Auditoría (H15): un evento que fallaba 5 veces iba a la DLQ y nadie se enteraba. El gauge
 * donatrack_broker_dlq_mensajes lo muestra en Prometheus y dispara la alerta MensajesEnDlq.
 */
class ProfundidadDlqTest {

    private final ActiveMQServer servidor = mock(ActiveMQServer.class);
    private final SimpleMeterRegistry registro = new SimpleMeterRegistry();

    private double profundidad() {
        new ProfundidadDlq(() -> servidor).bindTo(registro);
        return registro.get("donatrack.broker.dlq.mensajes").gauge().value();
    }

    @Test
    void publicaCuantosMensajesHayEnLaDlq() {
        Queue dlq = mock(Queue.class);
        when(dlq.getMessageCount()).thenReturn(3L);
        when(servidor.locateQueue(SimpleString.of("DLQ"))).thenReturn(dlq);

        assertThat(profundidad()).isEqualTo(3);
    }

    @Test
    void siLaDlqTodaviaNoExisteEsCero() {
        assertThat(profundidad()).isZero();
    }
}
