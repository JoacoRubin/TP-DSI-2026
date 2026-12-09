package ar.utn.donatrack.logistica.compartido.infrastructure.outbox;

import ar.utn.donatrack.contratos.Colas;
import ar.utn.donatrack.contratos.eventos.EventosLogistica;
import ar.utn.donatrack.soporte.mensajeria.PublicadorMensajes;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Auditoría (hallazgo crítico): con el broker caído, iniciar una ruta o confirmar una recepción devolvía 500 con el
 * cambio ya guardado, y Donaciones nunca se enteraba. Ahora los eventos de Logística pasan por una bandeja de salida.
 */
class OutboxLogisticaTest {

    private final RelojAjustable reloj = new RelojAjustable(Instant.parse("2026-12-09T12:00:00Z"));
    private final ObjectMapper json = JsonMapper.builder().findAndAddModules().build();
    private final BandejaEnMemoria bandeja = new BandejaEnMemoria();
    private final BrokerFalso broker = new BrokerFalso();
    private final PublicadorEventosConOutbox eventos =
            new PublicadorEventosConOutbox(new PublicadorColasConOutbox(bandeja, json, reloj));
    private final DespachadorOutbox despachador = new DespachadorOutbox(bandeja, broker, json, reloj);

    private EventosLogistica.RutaIniciada rutaIniciada() {
        return new EventosLogistica.RutaIniciada(UUID.randomUUID(), "AE123BC", List.of(UUID.randomUUID()),
                "http://localhost:8080/seguimiento", reloj.instant());
    }

    private EventosLogistica.EntregaRealizada entregaRealizada() {
        return new EventosLogistica.EntregaRealizada(UUID.randomUUID(), UUID.randomUUID(), "AE123BC", reloj.instant());
    }

    @Test
    void conElBrokerCaidoPublicarNoFallaYElEventoQuedaPendiente() {
        broker.caido = true;

        assertThatCode(() -> eventos.publicar(rutaIniciada())).doesNotThrowAnyException();

        assertThat(broker.intentos).as("publicar no toca el broker").isZero();
        assertThat(bandeja.mensajes).singleElement().satisfies(m -> {
            assertThat(m.estado()).isEqualTo(EstadoMensaje.PENDIENTE);
            assertThat(m.tipo()).isEqualTo("JMS:ruta.iniciada");
            assertThat(m.clave()).isEqualTo(Colas.DONACIONES_DESDE_LOGISTICA);
        });
    }

    @Test
    void cuandoVuelveElBrokerLosEventosSalenUnaVezYEnOrden() {
        EventosLogistica.RutaIniciada inicio = rutaIniciada();
        EventosLogistica.EntregaRealizada entrega = entregaRealizada();
        eventos.publicar(inicio);
        eventos.publicar(entrega);
        broker.caido = true;

        assertThat(despachador.despachar()).isZero();
        assertThat(broker.intentos).as("la entrega espera detrás del inicio de ruta").isEqualTo(1);

        broker.caido = false;
        reloj.avanzar(MensajeSaliente.ESPERA_MAXIMA);
        assertThat(despachador.despachar()).isEqualTo(2);
        assertThat(broker.publicados).containsExactly(inicio, entrega);
        assertThat(despachador.despachar()).as("no se reenvía lo ya enviado").isZero();
    }

    /** Auditoría (H5): con el tope de 20 intentos, una caída de más de una hora perdía el evento para siempre. */
    @Test
    void unaCaidaLargaDelBrokerNoAgotaElEvento() {
        eventos.publicar(rutaIniciada());
        broker.caido = true;

        for (int i = 0; i < 300; i++) {
            despachador.despachar();
            reloj.avanzar(MensajeSaliente.ESPERA_MAXIMA);
        }
        assertThat(bandeja.mensajes.get(0).estado()).isEqualTo(EstadoMensaje.PENDIENTE);

        broker.caido = false;
        assertThat(despachador.despachar()).isEqualTo(1);
        assertThat(MensajeSaliente.ESPERA_MAXIMA).as("H14: el broker vuelve y los eventos salen en segundos")
                .isEqualTo(java.time.Duration.ofSeconds(30));
    }

    @Test
    void losCincoEventosDeLogisticaTienenTipoLogico() {
        UUID id = UUID.randomUUID();
        Instant t = reloj.instant();
        eventos.publicar(new EventosLogistica.EntregaPlanificada(id, id, id, "AE123BC", t));
        eventos.publicar(rutaIniciada());
        eventos.publicar(entregaRealizada());
        eventos.publicar(new EventosLogistica.EntregaNoSatisfactoria(id, id, "no había nadie", t));
        eventos.publicar(new EventosLogistica.EntregaReprogramada(id, id, t));

        assertThat(despachador.despachar()).isEqualTo(5);
    }

    // ------------------------------------------------------------------ dobles

    static class BandejaEnMemoria implements BandejaSalida {
        final List<MensajeSaliente> mensajes = new ArrayList<>();
        private long secuencia;

        @Override
        public void guardar(MensajeSaliente m) {
            if (m.id() == null) {
                m.asignarId(++secuencia);
                mensajes.add(m);
            }
        }

        @Override
        public List<MensajeSaliente> pendientes(int limite) {
            return mensajes.stream().filter(m -> m.estado() == EstadoMensaje.PENDIENTE)
                    .sorted(Comparator.comparing(MensajeSaliente::id)).limit(limite).toList();
        }

        public long contar(EstadoMensaje estado) {
            return mensajes.stream().filter(m -> m.estado() == estado).count();
        }
    }

    static class BrokerFalso extends PublicadorMensajes {
        final List<Object> publicados = new ArrayList<>();
        boolean caido;
        int intentos;

        BrokerFalso() {
            super(null);
        }

        @Override
        public void publicar(String cola, Object mensaje) {
            intentos++;
            if (caido) {
                throw new IllegalStateException("Could not connect to broker URL: tcp://localhost:61616");
            }
            publicados.add(mensaje);
        }
    }

    static class RelojAjustable extends Clock {
        private Instant ahora;

        RelojAjustable(Instant inicio) {
            this.ahora = inicio;
        }

        void avanzar(Duration d) {
            ahora = ahora.plus(d);
        }

        @Override
        public Instant instant() {
            return ahora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
