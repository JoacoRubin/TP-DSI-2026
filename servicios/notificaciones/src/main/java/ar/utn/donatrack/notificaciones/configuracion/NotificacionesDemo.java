package ar.utn.donatrack.notificaciones.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo.DonacionDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.DonanteDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EntidadDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.notificaciones.Destinatario;
import ar.utn.donatrack.contratos.notificaciones.MedioNotificacion;
import ar.utn.donatrack.notificaciones.envios.domain.EstadoNotificacion;
import ar.utn.donatrack.notificaciones.envios.domain.Notificacion;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static ar.utn.donatrack.contratos.demo.DatosDemo.ADMIN_EMAIL;
import static ar.utn.donatrack.contratos.demo.DatosDemo.DONANTES;
import static ar.utn.donatrack.contratos.demo.DatosDemo.DONANTE_ANA;
import static ar.utn.donatrack.contratos.demo.DatosDemo.ENTIDADES;
import static ar.utn.donatrack.contratos.demo.DatosDemo.EN_CURSO;
import static ar.utn.donatrack.contratos.demo.DatosDemo.HISTORIA;

/**
 * Las bandejas de notificaciones de la demo, derivadas de la misma historia que siembran Donaciones, Logística e
 * Incentivos ({@code DatosDemo}): cada aviso corresponde a algo que la cuenta ve en el resto de la app, con su fecha.
 * Mismos tipos y textos que mandan los servicios en funcionamiento. Las de hace más de tres días quedan leídas.
 */
final class NotificacionesDemo {

    private static final String FRONT = "http://localhost:8080";
    private static final Duration YA_LEIDAS = Duration.ofDays(3);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    /** Las misiones de Ana, en el orden de sus entregas (ver el comentario de su historia en {@code DatosDemo}). */
    private static final List<List<String>> MISIONES_ANA = List.of(
            List.of("Primer paso 🌱", "Manos que llegan 🤝"), List.of("Constancia 🔥"), List.of("Versátil 🎨"),
            List.of("Hábil donador/a 📦"), List.of("Impacto real 🎯"));

    private NotificacionesDemo() {
    }

    static List<Notificacion> generar(Clock reloj) {
        Generador g = new Generador(reloj);
        DONANTES.forEach(d -> g.bienvenida(destinatario(d), reloj.instant().minus(Duration.ofDays(d.diasDeAntiguedad()))));
        ENTIDADES.forEach(e -> g.bienvenida(destinatario(e), reloj.instant().minus(Duration.ofDays(240))));

        HISTORIA.stream().filter(DonacionDemo::entregada).forEach(d -> {
            Instant registrada = d.registradaEn(reloj);
            g.asignada(d, d.entregadaA(), registrada.plus(Duration.ofHours(4)));
            g.salio(d, d.entregadaA(), d.patente(), registrada.plus(Duration.ofDays(1)));
            g.entregada(d, d.entregadaA(), d.patente(), d.entregadaEn(reloj));
        });

        for (EnCursoDemo e : EN_CURSO) {
            DonacionDemo d = e.donacion();
            Instant registrada = d.registradaEn(reloj);
            g.asignada(d, e.destino(), registrada.plus(Duration.ofHours(4)));
            Instant salida = e.etapa() == Etapa.EN_CAMINO ? e.salida(reloj) : registrada.plus(Duration.ofDays(1));
            if (e.etapa() == Etapa.EN_CAMINO || e.etapa() == Etapa.NO_RECIBIDA) {
                g.salio(d, e.destino(), e.patente(), salida);
            }
            if (e.etapa() == Etapa.NO_RECIBIDA) {
                g.fallida(d, e.destino(), salida.plus(Duration.ofHours(2)));
            }
        }

        List<DonacionDemo> entregadasDeAna = HISTORIA.stream()
                .filter(d -> d.donanteId().equals(DONANTE_ANA) && d.entregada())
                .sorted(Comparator.comparing(d -> d.entregadaEn(reloj))).toList();
        Destinatario ana = destinatario(donante(DONANTE_ANA));
        for (int i = 0; i < MISIONES_ANA.size() && i < entregadasDeAna.size(); i++) {
            Instant cuando = entregadasDeAna.get(i).entregadaEn(reloj).plus(Duration.ofMinutes(1));
            MISIONES_ANA.get(i).forEach(m -> g.mision(ana, m, cuando));
            if (i == 1) g.categoria(ana, "Sostenedor/a", cuando.plusSeconds(1));
            if (i == MISIONES_ANA.size() - 1) g.categoria(ana, "Transformador/a", cuando.plusSeconds(1));
        }
        return g.notificaciones;
    }

    /** El mismo aviso siempre con el mismo id: si el sembrador corriera dos veces, no se duplica. */
    static UUID id(String tipo, String clave, String email) {
        return UUID.nameUUIDFromBytes((tipo + "|" + clave + "|" + email).getBytes(StandardCharsets.UTF_8));
    }

    private static final class Generador {
        private final Clock reloj;
        private final List<Notificacion> notificaciones = new ArrayList<>();

        Generador(Clock reloj) { this.reloj = reloj; }

        void bienvenida(Destinatario d, Instant cuando) {
            agregar(d, "BIENVENIDA", "alta", "¡Bienvenida/o a DonaTrack!", "Hola " + d.nombre()
                    + ", ya tenés una cuenta en DonaTrack para seguir tus donaciones. Activala y elegí tu contraseña con el "
                    + "enlace de este correo (vence en 7 días).", cuando);
        }

        void asignada(DonacionDemo d, java.util.UUID entidadId, Instant cuando) {
            EntidadDemo e = entidad(entidadId);
            agregar(destinatario(e), "DONACION_ASIGNADA", d.id().toString(), "Se te asignó una donación",
                    "Recibirás " + d.titulo() + " para tu necesidad de " + d.subcategoria()
                            + ". Te avisaremos cuando el camión salga hacia tu dirección.", cuando);
            agregar(destinatario(donante(d.donanteId())), "DONACION_ASIGNADA", d.id().toString(), "¡Tu donación ya tiene destino!",
                    "Tu donación de " + d.titulo() + " fue asignada a " + e.razonSocial() + ". Podés seguir su estado en "
                            + FRONT + "/donante/donaciones", cuando);
        }

        void salio(DonacionDemo d, java.util.UUID entidadId, String patente, Instant cuando) {
            DonanteDemo dn = donante(d.donanteId());
            agregar(destinatario(entidad(entidadId)), "RUTA_INICIADA", d.id().toString(), "Tu donación está en camino",
                    "El camión " + patente + " salió del depósito con " + d.titulo() + ". Seguilo en tiempo real: "
                            + FRONT + "/entidad/seguimiento", cuando);
            agregar(destinatario(dn), "RUTA_INICIADA", d.id().toString(), "Tu donación salió hacia su destino",
                    "¡Gracias " + dn.nombre() + "! Tu donación (" + d.titulo() + ") ya viaja en el camión " + patente
                            + ". Seguilo en el mapa: " + FRONT + "/donante/seguimiento", cuando);
        }

        void entregada(DonacionDemo d, java.util.UUID entidadId, String patente, Instant cuando) {
            EntidadDemo e = entidad(entidadId);
            ZonedDateTime momento = cuando.atZone(reloj.getZone());
            String comprobante = "Comprobante de entrega — Donación: " + d.titulo() + " | Fecha: " + momento.format(FECHA)
                    + " | Hora: " + momento.format(HORA) + " | Camión: " + patente + " | N° "
                    + d.id().toString().substring(0, 8).toUpperCase();
            agregar(destinatario(e), "ENTREGA_REALIZADA", d.id().toString(), "Recepción confirmada", comprobante, cuando);
            agregar(destinatario(donante(d.donanteId())), "ENTREGA_REALIZADA", d.id().toString(), "¡Tu donación llegó a destino!",
                    "Tu donación fue recibida por " + e.razonSocial() + ". " + comprobante, cuando);
        }

        void fallida(DonacionDemo d, java.util.UUID entidadId, Instant cuando) {
            String detalle = "La entrega de " + d.titulo() + " no pudo concretarse. Motivo: La entidad estaba cerrada al "
                    + "llegar el camión. La donación volvió al depósito y será replanificada.";
            agregar(destinatario(entidad(entidadId)), "ENTREGA_FALLIDA", d.id().toString(), "Entrega no realizada", detalle, cuando);
            agregar(destinatario(donante(d.donanteId())), "ENTREGA_FALLIDA", d.id().toString(), "Novedades sobre tu donación",
                    detalle, cuando);
            agregar(Destinatario.porEmail("Administración", ADMIN_EMAIL), "ENTREGA_FALLIDA", d.id().toString(),
                    "[Revisión requerida] Entrega fallida", detalle + " Donación " + d.id(), cuando);
        }

        void mision(Destinatario d, String misionConIcono, Instant cuando) {
            int espacio = misionConIcono.lastIndexOf(' ');
            String nombre = misionConIcono.substring(0, espacio);
            agregar(d, "MISION_CUMPLIDA", nombre, "¡Misión cumplida! " + misionConIcono.substring(espacio + 1),
                    "Completaste la misión \"" + nombre + "\" y ganaste una nueva insignia. ¡Seguí así!", cuando);
        }

        void categoria(Destinatario d, String etiqueta, Instant cuando) {
            agregar(d, "CATEGORIA", etiqueta, "¡Subiste de categoría!",
                    "Ahora sos " + etiqueta + " en DonaTrack. Tu compromiso transforma realidades.", cuando);
        }

        private void agregar(Destinatario d, String tipo, String clave, String asunto, String mensaje, Instant cuando) {
            boolean leida = cuando.isBefore(reloj.instant().minus(YA_LEIDAS));
            notificaciones.add(new Notificacion(id(tipo, clave, d.email()), d, asunto, mensaje, tipo, "demo",
                    null, MedioNotificacion.EMAIL, EstadoNotificacion.ENVIADA, 1, null, cuando, cuando, leida));
        }
    }

    // Como lo arman Donaciones (comoDestinatario): los demo prefieren email.
    private static Destinatario destinatario(DonanteDemo d) {
        return new Destinatario(d.nombreCompleto(), d.email(), d.telefono(), null, MedioNotificacion.EMAIL);
    }

    private static Destinatario destinatario(EntidadDemo e) {
        return new Destinatario(e.razonSocial(), e.email(), e.telefono(), null, MedioNotificacion.EMAIL);
    }

    private static DonanteDemo donante(UUID id) {
        return DONANTES.stream().filter(d -> d.id().equals(id)).findFirst().orElseThrow();
    }

    private static EntidadDemo entidad(UUID id) {
        return ENTIDADES.stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow();
    }
}
