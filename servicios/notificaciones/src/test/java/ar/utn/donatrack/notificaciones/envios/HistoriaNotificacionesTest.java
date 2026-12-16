package ar.utn.donatrack.notificaciones.envios;

import ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException;
import ar.utn.donatrack.contratos.notificaciones.Destinatario;
import ar.utn.donatrack.contratos.notificaciones.MedioNotificacion;
import ar.utn.donatrack.contratos.notificaciones.SolicitudNotificacion;
import ar.utn.donatrack.notificaciones.envios.application.ConsultarNotificaciones;
import ar.utn.donatrack.notificaciones.envios.application.EnviarNotificacion;
import ar.utn.donatrack.notificaciones.envios.domain.EstadoNotificacion;
import ar.utn.donatrack.notificaciones.envios.domain.Notificacion;
import ar.utn.donatrack.notificaciones.envios.domain.NotificacionRepositorio;
import ar.utn.donatrack.notificaciones.envios.domain.SelectorCanal;
import ar.utn.donatrack.notificaciones.envios.infrastructure.canales.CanalSimulado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * La historia completa de los avisos de una donación, para mostrar en la presentación.
 *
 * <p>Ana dona y el Hogar de Niños la recibe. Cada evento del sistema llega al Servicio de Notificaciones como una
 * {@link SolicitudNotificacion}, igual que por la cola: mismos tipos y mismos textos que arman Donaciones e Incentivos.
 * El servicio la guarda, la manda por el canal que corresponde (simulado: deja una línea en el log) y la deja en la
 * bandeja de la persona, que la ve como no leída hasta que la abre.
 *
 * <p>Corre los casos de uso reales ({@link EnviarNotificacion}, {@link ConsultarNotificaciones}) con el
 * {@link CanalSimulado} real para EMAIL, SMS y WHATSAPP. Lo único reemplazado es la base, por un repositorio en memoria.
 */
class HistoriaNotificacionesTest {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    // Ana prefiere WhatsApp; el Hogar, SMS. La bienvenida va siempre por email (lleva el enlace de activación).
    private static final Destinatario ANA =
            new Destinatario("Ana Gómez", "ana@donatrack.org", null, "+54 9 11 5555-0101", MedioNotificacion.WHATSAPP);
    private static final Destinatario HOGAR =
            new Destinatario("Hogar de Niños Medrano", "hogar@donatrack.org", "+54 11 4300-1200", null, MedioNotificacion.SMS);

    private final RelojQueAvanza reloj = new RelojQueAvanza(Instant.parse("2026-12-01T12:00:00Z"));
    private final Repo repo = new Repo();
    private final SelectorCanal canales = new SelectorCanal(List.of(new CanalSimulado(MedioNotificacion.EMAIL),
            new CanalSimulado(MedioNotificacion.SMS), new CanalSimulado(MedioNotificacion.WHATSAPP)));
    private final EnviarNotificacion notificador = new EnviarNotificacion(repo, canales, reloj);
    private final ConsultarNotificaciones bandeja = new ConsultarNotificaciones(repo);

    @BeforeEach
    void ocurreLaHistoria() {
        // 1. Alta: Ana se registra en el depósito; el Hogar, desde administración.
        evento(Destinatario.porEmail(ANA.nombre(), ANA.email()), "BIENVENIDA", "donaciones", "¡Bienvenida/o a DonaTrack!",
                "Hola Ana Gómez, ya tenés una cuenta en DonaTrack para seguir tus donaciones. Activala y elegí tu contraseña en: http://localhost:8080/activar?token=… (el enlace vence en 7 días).");
        evento(Destinatario.porEmail(HOGAR.nombre(), HOGAR.email()), "BIENVENIDA", "donaciones", "¡Bienvenida/o a DonaTrack!",
                "Hola Hogar de Niños Medrano, ya tenés una cuenta en DonaTrack. Activala y elegí tu contraseña en: http://localhost:8080/activar?token=… (el enlace vence en 7 días).");

        // 2. Administración asigna la donación de Ana a una necesidad del Hogar.
        evento(HOGAR, "DONACION_ASIGNADA", "donaciones", "Se te asignó una donación",
                "Recibirás 10 unidades de Camperas de abrigo para tu necesidad \"Abrigo para el invierno\". Te avisaremos cuando el camión salga hacia tu dirección.");
        evento(ANA, "DONACION_ASIGNADA", "donaciones", "¡Tu donación ya tiene destino!",
                "Tu donación de 10 unidades de Camperas de abrigo fue asignada a Hogar de Niños Medrano. Podés seguir su estado en http://localhost:8080/donante/donaciones");

        // 3. El chofer inicia la ruta: la donación está en traslado.
        evento(HOGAR, "RUTA_INICIADA", "donaciones", "Tu donación está en camino",
                "El camión AF456DE salió del depósito con 10 unidades de Camperas de abrigo. Seguilo en tiempo real: http://localhost:8080/entidad/seguimiento");
        evento(ANA, "RUTA_INICIADA", "donaciones", "Tu donación salió hacia su destino",
                "¡Gracias Ana! Tu donación (10 unidades de Camperas de abrigo) ya viaja en el camión AF456DE. Seguilo en el mapa: http://localhost:8080/donante/seguimiento");

        // 4. El Hogar confirma la recepción con foto.
        evento(HOGAR, "ENTREGA_REALIZADA", "donaciones", "Recepción confirmada",
                "Comprobante de recepción | 10 unidades de Camperas de abrigo | Camión: AF456DE | N° 0000F020");
        evento(ANA, "ENTREGA_REALIZADA", "donaciones", "¡Tu donación llegó a destino!",
                "Tu donación fue recibida por Hogar de Niños Medrano. Comprobante de recepción | 10 unidades de Camperas de abrigo | Camión: AF456DE | N° 0000F020");

        // 5. Incentivos: con esa entrega Ana cumple una misión y sube de categoría.
        evento(ANA, "MISION_CUMPLIDA", "incentivos", "¡Misión cumplida! 🧥",
                "Completaste la misión \"Abrigo que llega\" y ganaste una nueva insignia. ¡Seguí así!");
        evento(ANA, "CATEGORIA", "incentivos", "¡Subiste de categoría!",
                "Ahora sos Transformador/a en DonaTrack. Tu compromiso transforma realidades.");

        // 6. Otra donación de Ana no se pudo entregar: el Hogar no estaba abierto.
        evento(HOGAR, "ENTREGA_FALLIDA", "donaciones", "Entrega no realizada",
                "La entrega de 12 unidades de Frazadas no pudo concretarse. Motivo: el establecimiento estaba cerrado. La donación volvió al depósito y será replanificada.");
        evento(ANA, "ENTREGA_FALLIDA", "donaciones", "Novedades sobre tu donación",
                "La entrega de 12 unidades de Frazadas no pudo concretarse. Motivo: el establecimiento estaba cerrado. La donación volvió al depósito y será replanificada.");
    }

    @Test
    void laDonanteRecibeLosAvisosDeCadaPasoDeSuDonacion() {
        List<Notificacion> deAna = bandeja.de(ANA.email());
        imprimir("Bandeja de Ana (donante)", deAna);

        assertThat(deAna).extracting(Notificacion::tipo).containsExactly(
                "ENTREGA_FALLIDA", "CATEGORIA", "MISION_CUMPLIDA", "ENTREGA_REALIZADA",
                "RUTA_INICIADA", "DONACION_ASIGNADA", "BIENVENIDA"); // la más nueva arriba
        assertThat(deAna).allSatisfy(n -> {
            assertThat(n.estado()).isEqualTo(EstadoNotificacion.ENVIADA);
            assertThat(n.leida()).isFalse();
        });
    }

    @Test
    void laEntidadRecibeLosAvisosDeLoQueLeVaALlegar() {
        List<Notificacion> delHogar = bandeja.de(HOGAR.email());
        imprimir("Bandeja del Hogar de Niños (entidad)", delHogar);

        assertThat(delHogar).extracting(Notificacion::tipo).containsExactly(
                "ENTREGA_FALLIDA", "ENTREGA_REALIZADA", "RUTA_INICIADA", "DONACION_ASIGNADA", "BIENVENIDA");
        assertThat(delHogar).extracting(Notificacion::estado).containsOnly(EstadoNotificacion.ENVIADA);
    }

    @Test
    void cadaAvisoSalePorElMedioPreferidoSalvoLaBienvenidaQueVaPorEmail() {
        assertThat(bandeja.de(ANA.email())).allSatisfy(n -> assertThat(n.medioUtilizado())
                .isEqualTo(n.tipo().equals("BIENVENIDA") ? MedioNotificacion.EMAIL : MedioNotificacion.WHATSAPP));
        assertThat(bandeja.de(HOGAR.email())).allSatisfy(n -> assertThat(n.medioUtilizado())
                .isEqualTo(n.tipo().equals("BIENVENIDA") ? MedioNotificacion.EMAIL : MedioNotificacion.SMS));
    }

    @Test
    void alAbrirUnAvisoQuedaLeidoYLosDemasSiguenSinLeer() {
        Notificacion entregada = buscar(ANA, "ENTREGA_REALIZADA");

        bandeja.marcarLeida(entregada.id(), "ANA@donatrack.org"); // el email no distingue mayúsculas

        List<Notificacion> deAna = bandeja.de(ANA.email());
        imprimir("Bandeja de Ana después de abrir \"¡Tu donación llegó a destino!\"", deAna);
        assertThat(deAna).filteredOn(Notificacion::leida).extracting(Notificacion::id).containsExactly(entregada.id());
        assertThat(deAna).filteredOn(n -> !n.leida()).hasSize(6);
    }

    @Test
    void nadieLeeNiMarcaLosAvisosDeOtraPersona() {
        Notificacion delHogar = buscar(HOGAR, "DONACION_ASIGNADA");

        assertThat(bandeja.de(ANA.email())).doesNotContain(delHogar);
        assertThatThrownBy(() -> bandeja.marcarLeida(delHogar.id(), ANA.email()))
                .isInstanceOf(OperacionNoPermitidaException.class);
        assertThat(buscar(HOGAR, "DONACION_ASIGNADA").leida()).isFalse();
    }

    private void evento(Destinatario d, String tipo, String origen, String asunto, String mensaje) {
        reloj.avanzar(Duration.ofHours(5));
        notificador.ejecutar(new SolicitudNotificacion(UUID.randomUUID(), d, asunto, mensaje, tipo, origen, null,
                reloj.instant()));
    }

    private Notificacion buscar(Destinatario d, String tipo) {
        return bandeja.de(d.email()).stream().filter(n -> n.tipo().equals(tipo)).findFirst().orElseThrow();
    }

    /** Lo que vería la persona en la solapa Notificaciones: estado, fecha, medio y mensaje. */
    private static void imprimir(String titulo, List<Notificacion> notificaciones) {
        DateTimeFormatter fecha = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZONA);
        StringBuilder sb = new StringBuilder("\n=== ").append(titulo).append(" ===\n");
        for (Notificacion n : notificaciones) {
            sb.append(n.leida() ? "   leída " : " ● nueva ").append(fecha.format(n.creadaEn()))
                    .append("  [").append(n.medioUtilizado()).append(" · ").append(n.estado()).append("]  ")
                    .append(n.asunto()).append('\n')
                    .append("          ").append(n.mensaje()).append('\n');
        }
        System.out.print(sb);
    }

    /** Reloj fijo que la historia hace avanzar entre evento y evento. */
    private static final class RelojQueAvanza extends Clock {
        private Instant ahora;

        RelojQueAvanza(Instant inicio) { this.ahora = inicio; }

        void avanzar(Duration d) { ahora = ahora.plus(d); }

        @Override public ZoneId getZone() { return ZONA; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    /** La base en memoria: la bandeja ordena de la más nueva a la más vieja, como la consulta JPA. */
    private static final class Repo implements NotificacionRepositorio {
        private final Map<UUID, Notificacion> datos = new LinkedHashMap<>();

        public Optional<Notificacion> buscar(UUID id) { return Optional.ofNullable(datos.get(id)); }
        public void guardar(Notificacion n) { datos.put(n.id(), n); }
        public List<Notificacion> reintentables(int max) {
            return datos.values().stream().filter(Notificacion::esReintentable).limit(max).toList();
        }
        public List<Notificacion> deDestinatario(String email, int limite) {
            return new ArrayList<>(datos.values()).stream()
                    .filter(n -> n.destinatario().email().equalsIgnoreCase(email))
                    .sorted(Comparator.comparing(Notificacion::creadaEn).reversed())
                    .limit(limite).toList();
        }
    }
}
