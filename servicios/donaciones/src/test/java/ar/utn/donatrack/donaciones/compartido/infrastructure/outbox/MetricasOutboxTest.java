package ar.utn.donatrack.donaciones.compartido.infrastructure.outbox;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auditoría (H15): con el broker caído los servicios seguían "sanos" y nada mostraba que los mensajes
 * se acumulaban. El gauge del outbox lo hace visible en Prometheus (y dispara la alerta OutboxAtrasado).
 */
class MetricasOutboxTest {

    @Test
    void publicaCuantosMensajesHayPendientesYFallidos() {
        OutboxLogisticaTest.BandejaEnMemoria bandeja = new OutboxLogisticaTest.BandejaEnMemoria();
        SimpleMeterRegistry registro = new SimpleMeterRegistry();
        new MetricasOutbox(bandeja).bindTo(registro);
        Instant ahora = Instant.parse("2026-12-09T12:00:00Z");

        bandeja.guardar(MensajeSaliente.nuevo("JMS:x", "c1", "{}", ahora));
        bandeja.guardar(MensajeSaliente.nuevo("JMS:x", "c2", "{}", ahora));
        MensajeSaliente rechazado = MensajeSaliente.nuevo("JMS:x", "c3", "{}", ahora);
        rechazado.registrarFallo("rechazado", true, ahora);
        bandeja.guardar(rechazado);

        assertThat(registro.get("donatrack.outbox.mensajes").tag("estado", "PENDIENTE").gauge().value()).isEqualTo(2);
        assertThat(registro.get("donatrack.outbox.mensajes").tag("estado", "FALLIDO").gauge().value()).isEqualTo(1);
    }
}
