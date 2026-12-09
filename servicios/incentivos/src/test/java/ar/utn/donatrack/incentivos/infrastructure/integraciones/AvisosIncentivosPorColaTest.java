package ar.utn.donatrack.incentivos.infrastructure.integraciones;

import ar.utn.donatrack.contratos.Colas;
import ar.utn.donatrack.contratos.eventos.EventosDonaciones;
import ar.utn.donatrack.contratos.notificaciones.MedioNotificacion;
import ar.utn.donatrack.contratos.notificaciones.SolicitudNotificacion;
import ar.utn.donatrack.incentivos.actividad.domain.ActividadDonacion;
import ar.utn.donatrack.incentivos.actividad.domain.ActividadRepositorio;
import ar.utn.donatrack.incentivos.infrastructure.outbox.BandejaSalida;
import ar.utn.donatrack.incentivos.infrastructure.outbox.MensajeSaliente;
import ar.utn.donatrack.incentivos.infrastructure.outbox.PublicadorColasConOutbox;
import ar.utn.donatrack.incentivos.misiones.application.AplicadorProgreso;
import ar.utn.donatrack.incentivos.misiones.application.ProcesarDonacionEntregada;
import ar.utn.donatrack.incentivos.misiones.application.ProcesarDonacionRegistrada;
import ar.utn.donatrack.incentivos.misiones.domain.CatalogoMisiones;
import ar.utn.donatrack.incentivos.misiones.domain.CategoriaDonante;
import ar.utn.donatrack.incentivos.misiones.domain.InsigniaObtenida;
import ar.utn.donatrack.incentivos.misiones.domain.MotorIncentivos;
import ar.utn.donatrack.incentivos.misiones.domain.PerfilDonante;
import ar.utn.donatrack.incentivos.misiones.domain.Repositorios;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Entrega 2, req. 2: "notificar a la persona donante al cumplir una misión" (y al cambiar de categoría).
 * <p>
 * Recorre la cadena real de Incentivos, sin Spring ni broker: evento de Donaciones → caso de uso →
 * motor de misiones → {@link NotificadorPorCola} → outbox. Verifica que el aviso queda registrado para
 * la cola {@link Colas#NOTIFICACIONES} con el contenido que después envía el Servicio de Notificaciones.
 * Que el outbox lo despache al broker lo cubre {@code OutboxIncentivosTest}.
 */
class AvisosIncentivosPorColaTest {

    static final Instant OCTUBRE = Instant.parse("2026-10-15T12:00:00Z");
    static final Instant NOVIEMBRE = Instant.parse("2026-11-16T12:00:00Z");

    final RelojMovil reloj = new RelojMovil(OCTUBRE);
    final ObjectMapper json = JsonMapper.builder().findAndAddModules().build();
    final Bandeja bandeja = new Bandeja();
    final Actividades actividades = new Actividades();
    final Perfiles perfiles = new Perfiles();

    final AplicadorProgreso aplicador = new AplicadorProgreso(new MotorIncentivos(CatalogoMisiones.predeterminado()),
            actividades, perfiles, new Insignias(),
            new NotificadorPorCola(new PublicadorColasConOutbox(bandeja, json, reloj)),
            (perfil, insignia, texto) -> { }, reloj);
    final ProcesarDonacionRegistrada registrada = new ProcesarDonacionRegistrada(actividades, perfiles, aplicador, reloj);
    final ProcesarDonacionEntregada entregada = new ProcesarDonacionEntregada(actividades, perfiles, aplicador);

    final UUID lucia = UUID.randomUUID();

    /** Lucía prefiere WhatsApp: el aviso debe llevar ese medio para que Notificaciones lo respete. */
    EventosDonaciones.DonacionRegistrada donacion(UUID id) {
        var resumen = new EventosDonaciones.DonanteResumen(lucia, "Lucía Gómez", "lucia@donatrack.org",
                "+54 11 4789-1122", "+54 11 4789-1122", MedioNotificacion.WHATSAPP, true, false);
        return new EventosDonaciones.DonacionRegistrada(id, UUID.randomUUID(), resumen, "Alimentos", "Fideos secos",
                10, reloj.instant());
    }

    @Test
    void alCumplirUnaMisionQuedaEncoladoElAvisoParaLaDonanteConSuMedioPreferido() {
        registrada.ejecutar(donacion(UUID.randomUUID())); // primera donación → misión "Primer paso"

        assertThat(avisos()).singleElement().satisfies(aviso -> {
            assertThat(aviso.tipo()).isEqualTo("MISION_CUMPLIDA");
            assertThat(aviso.origen()).isEqualTo("incentivos");
            assertThat(aviso.asunto()).startsWith("¡Misión cumplida!");
            assertThat(aviso.mensaje()).contains("\"Primer paso\"");
            assertThat(aviso.destinatario().nombre()).isEqualTo("Lucía Gómez");
            assertThat(aviso.destinatario().email()).isEqualTo("lucia@donatrack.org");
            assertThat(aviso.destinatario().whatsapp()).isEqualTo("+54 11 4789-1122");
            assertThat(aviso.destinatario().medioPreferido()).isEqualTo(MedioNotificacion.WHATSAPP);
        });
        assertThat(bandeja.mensajes).allSatisfy(m -> assertThat(m.clave()).isEqualTo(Colas.NOTIFICACIONES));
    }

    @Test
    void unaDonacionQueNoCompletaNingunaMisionNoGeneraAvisos() {
        registrada.ejecutar(donacion(UUID.randomUUID()));
        bandeja.mensajes.clear();

        registrada.ejecutar(donacion(UUID.randomUUID())); // la siguiente misión pide una entrega exitosa

        assertThat(avisos()).isEmpty();
    }

    @Test
    void unEventoRepetidoNoDuplicaElAviso() {
        var evento = donacion(UUID.randomUUID());

        registrada.ejecutar(evento);
        registrada.ejecutar(evento); // el broker garantiza "al menos una vez"

        assertThat(avisos()).hasSize(1);
    }

    @Test
    void alCompletarLasTresMisionesDeColaboradoraSeAvisaCadaMisionYElAscensoDeCategoria() {
        UUID octubre = UUID.randomUUID();
        registrada.ejecutar(donacion(octubre));                                       // COL-1 Primer paso
        entregada.ejecutar(new EventosDonaciones.DonacionEntregada(octubre, lucia, UUID.randomUUID(),
                OCTUBRE.plusSeconds(3600)));                                         // COL-2 Manos que llegan
        reloj.ir(NOVIEMBRE);
        registrada.ejecutar(donacion(UUID.randomUUID()));                             // COL-3 Constancia (2 meses)

        assertThat(avisos()).extracting(SolicitudNotificacion::tipo)
                .containsExactly("MISION_CUMPLIDA", "MISION_CUMPLIDA", "MISION_CUMPLIDA", "CATEGORIA");
        assertThat(avisos()).extracting(SolicitudNotificacion::mensaje).satisfiesExactly(
                m -> assertThat(m).contains("Primer paso"),
                m -> assertThat(m).contains("Manos que llegan"),
                m -> assertThat(m).contains("Constancia"),
                m -> assertThat(m).contains(CategoriaDonante.SOSTENEDOR.etiqueta()));
        assertThat(perfiles.buscar(lucia)).get().extracting(PerfilDonante::categoria)
                .isEqualTo(CategoriaDonante.SOSTENEDOR);
    }

    /** Lo que efectivamente viajará por la cola: se lee del payload JSON del outbox. */
    List<SolicitudNotificacion> avisos() {
        return bandeja.mensajes.stream().map(m -> {
            try {
                return json.readValue(m.payload(), SolicitudNotificacion.class);
            } catch (Exception e) {
                throw new IllegalStateException("Payload ilegible: " + m.payload(), e);
            }
        }).toList();
    }

    // ------------------------------------------------------------------ dobles en memoria

    static class RelojMovil extends Clock {
        private Instant ahora;

        RelojMovil(Instant inicio) { this.ahora = inicio; }

        void ir(Instant instante) { this.ahora = instante; }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    static class Bandeja implements BandejaSalida {
        final List<MensajeSaliente> mensajes = new ArrayList<>();

        @Override public void guardar(MensajeSaliente m) { mensajes.add(m); }
        @Override public List<MensajeSaliente> pendientes(int limite) { return mensajes.stream().limit(limite).toList(); }
        public long contar(ar.utn.donatrack.incentivos.infrastructure.outbox.EstadoMensaje e) { return mensajes.stream().filter(m -> m.estado() == e).count(); }
    }

    static class Actividades implements ActividadRepositorio {
        final Map<UUID, ActividadDonacion> porDonacion = new LinkedHashMap<>();

        public Optional<ActividadDonacion> buscar(UUID id) { return Optional.ofNullable(porDonacion.get(id)); }
        public List<ActividadDonacion> deDonante(UUID id) {
            return porDonacion.values().stream().filter(a -> a.donanteId().equals(id)).toList();
        }
        public void guardar(ActividadDonacion a) { porDonacion.put(a.donacionId(), a); }
        public void eliminar(UUID id) { porDonacion.remove(id); }
    }

    static class Perfiles implements Repositorios.PerfilRepositorio {
        final Map<UUID, PerfilDonante> porId = new LinkedHashMap<>();

        public Optional<PerfilDonante> buscar(UUID id) { return Optional.ofNullable(porId.get(id)); }
        public List<PerfilDonante> buscarTodos(List<UUID> ids) { return ids.stream().map(porId::get).toList(); }
        public void guardar(PerfilDonante p) { porId.put(p.donanteId(), p); }
    }

    static class Insignias implements Repositorios.InsigniaRepositorio {
        public List<InsigniaObtenida> deDonante(UUID id) { return List.of(); }
        public List<InsigniaObtenida> obtenidasEntre(Instant desde, Instant hasta) { return List.of(); }
        public void guardarTodas(List<InsigniaObtenida> insignias) { }
    }
}
