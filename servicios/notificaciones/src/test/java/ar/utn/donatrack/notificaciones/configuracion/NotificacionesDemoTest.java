package ar.utn.donatrack.notificaciones.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo.DonacionDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.DonanteDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EntidadDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.notificaciones.MedioNotificacion;
import ar.utn.donatrack.notificaciones.envios.domain.EstadoNotificacion;
import ar.utn.donatrack.notificaciones.envios.domain.Notificacion;
import ar.utn.donatrack.notificaciones.envios.domain.NotificacionRepositorio;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ar.utn.donatrack.contratos.demo.DatosDemo.ADMIN_EMAIL;
import static ar.utn.donatrack.contratos.demo.DatosDemo.DONACION_HISTORICA_1;
import static ar.utn.donatrack.contratos.demo.DatosDemo.DONANTES;
import static ar.utn.donatrack.contratos.demo.DatosDemo.DONANTE_ANA_EMAIL;
import static ar.utn.donatrack.contratos.demo.DatosDemo.ENTIDADES;
import static ar.utn.donatrack.contratos.demo.DatosDemo.ENTIDAD_HOGAR_EMAIL;
import static ar.utn.donatrack.contratos.demo.DatosDemo.EN_CURSO;
import static ar.utn.donatrack.contratos.demo.DatosDemo.HISTORIA;
import static ar.utn.donatrack.contratos.demo.DatosDemo.ZONA;
import static org.assertj.core.api.Assertions.assertThat;

/** Las bandejas demo cuentan lo mismo que la historia sembrada en Donaciones, Logística e Incentivos. */
class NotificacionesDemoTest {

    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-17T20:00:00Z"), ZONA);
    private final List<Notificacion> todas = NotificacionesDemo.generar(reloj);

    @Test
    void cadaCuentaDemoTieneSuBienvenida() {
        List<String> cuentas = new java.util.ArrayList<>(DONANTES.stream().map(DonanteDemo::email).toList());
        cuentas.addAll(ENTIDADES.stream().map(EntidadDemo::email).toList());

        assertThat(cuentas).allSatisfy(email -> assertThat(de(email, "BIENVENIDA")).hasSize(1));
    }

    @Test
    void unaEntregaDeLaHistoriaAvisaCadaPasoAlDonanteYALaEntidadEnOrden() {
        DonacionDemo frazadas = HISTORIA.stream().filter(d -> d.id().equals(DONACION_HISTORICA_1)).findFirst().orElseThrow();

        for (String email : List.of(DONANTE_ANA_EMAIL, ENTIDAD_HOGAR_EMAIL)) {
            List<Notificacion> pasos = sobre(email, frazadas.titulo());
            assertThat(pasos).extracting(Notificacion::tipo)
                    .containsExactly("DONACION_ASIGNADA", "RUTA_INICIADA", "ENTREGA_REALIZADA");
            assertThat(pasos.get(2).creadaEn()).isEqualTo(frazadas.entregadaEn(reloj));
        }
        assertThat(sobre(DONANTE_ANA_EMAIL, frazadas.titulo()).get(2).mensaje()).contains("Hogar de Niños Medrano");
    }

    @Test
    void lasQueSiguenEnElDepositoNoTienenAvisos() {
        HISTORIA.stream().filter(d -> !d.entregada()).forEach(d -> {
            String email = donante(d.donanteId()).email();
            assertThat(sobre(email, d.titulo())).as(d.titulo()).isEmpty();
        });
    }

    @Test
    void cadaCamionEnCaminoAvisoSuSalidaYEseAvisoSigueSinLeer() {
        EN_CURSO.stream().filter(e -> e.etapa() == Etapa.EN_CAMINO).forEach(e -> {
            String email = donante(e.donacion().donanteId()).email();
            Notificacion salio = sobre(email, e.donacion().titulo()).stream()
                    .filter(n -> n.tipo().equals("RUTA_INICIADA")).findFirst().orElseThrow();
            assertThat(salio.creadaEn()).isEqualTo(e.salida(reloj));
            assertThat(salio.mensaje()).contains(e.patente());
            assertThat(salio.leida()).isFalse();
        });
    }

    @Test
    void laEntregaFallidaLeLlegaAlDonanteALaEntidadYAAdministracion() {
        EnCursoDemo fallida = EN_CURSO.stream().filter(e -> e.etapa() == Etapa.NO_RECIBIDA).findFirst().orElseThrow();
        String titulo = fallida.donacion().titulo();
        String entidad = ENTIDADES.stream().filter(x -> x.id().equals(fallida.destino())).findFirst().orElseThrow().email();

        assertThat(sobre(donante(fallida.donacion().donanteId()).email(), titulo)).extracting(Notificacion::tipo)
                .containsExactly("DONACION_ASIGNADA", "RUTA_INICIADA", "ENTREGA_FALLIDA");
        assertThat(sobre(entidad, titulo)).extracting(Notificacion::tipo).endsWith("ENTREGA_FALLIDA");
        assertThat(sobre(ADMIN_EMAIL, titulo)).extracting(Notificacion::tipo).containsExactly("ENTREGA_FALLIDA");
    }

    /** Las insignias de Ana en Incentivos: dos el primer mes y una por mes después; dos ascensos. */
    @Test
    void anaTieneSusMisionesCumplidasYSusDosSubidasDeCategoria() {
        assertThat(de(DONANTE_ANA_EMAIL, "MISION_CUMPLIDA")).extracting(Notificacion::mensaje)
                .map(m -> m.replaceAll(".*misión \"([^\"]+)\".*", "$1"))
                .containsExactly("Primer paso", "Manos que llegan", "Constancia", "Versátil", "Hábil donador/a", "Impacto real");
        assertThat(de(DONANTE_ANA_EMAIL, "CATEGORIA")).extracting(Notificacion::mensaje)
                .containsExactly("Ahora sos Sostenedor/a en DonaTrack. Tu compromiso transforma realidades.",
                        "Ahora sos Transformador/a en DonaTrack. Tu compromiso transforma realidades.");
        // Sube al cerrar las misiones de su categoría: Sostenedor/a con Constancia, Transformador/a con Impacto real.
        List<String> enOrden = todas.stream().filter(n -> n.destinatario().email().equals(DONANTE_ANA_EMAIL))
                .filter(n -> n.tipo().equals("MISION_CUMPLIDA") || n.tipo().equals("CATEGORIA"))
                .sorted(Comparator.comparing(Notificacion::creadaEn))
                .map(n -> n.mensaje().replaceAll(".*misión \"([^\"]+)\".*|Ahora sos (\\S+) .*", "$1$2")).toList();
        assertThat(enOrden).containsExactly("Primer paso", "Manos que llegan", "Constancia", "Sostenedor/a",
                "Versátil", "Hábil donador/a", "Impacto real", "Transformador/a");
    }

    @Test
    void todasSalieronPorEmailEnElPasadoYLasDeHaceMasDeTresDiasEstanLeidas() {
        Instant hace3Dias = reloj.instant().minus(Duration.ofDays(3));
        assertThat(todas).allSatisfy(n -> {
            assertThat(n.estado()).isEqualTo(EstadoNotificacion.ENVIADA);
            assertThat(n.medioUtilizado()).isEqualTo(MedioNotificacion.EMAIL);
            assertThat(n.creadaEn()).isBefore(reloj.instant());
            assertThat(n.leida()).isEqualTo(n.creadaEn().isBefore(hace3Dias));
        });
        assertThat(todas).extracting(Notificacion::id).doesNotHaveDuplicates();
        assertThat(todas).filteredOn(n -> !n.leida()).isNotEmpty();
    }

    @Test
    void elSembradorCargaUnaSolaVez() {
        Repo repo = new Repo();
        SembradorNotificacionesDemo sembrador = new SembradorNotificacionesDemo(repo, reloj);

        sembrador.run(null);
        int primera = repo.datos.size();
        sembrador.run(null);

        assertThat(primera).isEqualTo(todas.size());
        assertThat(repo.datos).hasSize(primera);
    }

    // ---------------------------------------------------------------- ayudas

    private List<Notificacion> de(String email, String tipo) {
        return todas.stream().filter(n -> n.destinatario().email().equals(email) && n.tipo().equals(tipo))
                .sorted(Comparator.comparing(Notificacion::creadaEn)).toList();
    }

    private List<Notificacion> sobre(String email, String tituloDonacion) {
        return todas.stream().filter(n -> n.destinatario().email().equals(email) && n.mensaje().contains(tituloDonacion))
                .filter(n -> !n.tipo().equals("BIENVENIDA"))
                .sorted(Comparator.comparing(Notificacion::creadaEn)).toList();
    }

    private static DonanteDemo donante(UUID id) {
        return DONANTES.stream().filter(d -> d.id().equals(id)).findFirst().orElseThrow();
    }

    private static final class Repo implements NotificacionRepositorio {
        final Map<UUID, Notificacion> datos = new LinkedHashMap<>();

        public Optional<Notificacion> buscar(UUID id) { return Optional.ofNullable(datos.get(id)); }
        public void guardar(Notificacion n) { datos.put(n.id(), n); }
        public List<Notificacion> reintentables(int max) { return List.of(); }
        public List<Notificacion> deDestinatario(String email, int limite) { return List.of(); }
    }
}
