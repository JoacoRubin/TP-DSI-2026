package ar.utn.donatrack.contratos.demo;

import ar.utn.donatrack.contratos.depositos.Deposito;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Hallazgo de la demo: Incentivos sembraba 4 donaciones de Ana con IDs al azar que Donaciones no tenía
 * (el panel decía 7 donaciones y "Mis donaciones" listaba 6). Ahora los tres servicios siembran la MISMA
 * historia; este test fija sus invariantes.
 */
class HistoriaDemoTest {

    private final ZoneId zona = ZoneId.of("America/Argentina/Buenos_Aires");
    private final Clock reloj = Clock.fixed(Instant.parse("2026-11-24T15:00:00Z"), zona);

    private List<DatosDemo.DonacionDemo> de(UUID donante) {
        return DatosDemo.HISTORIA.stream().filter(d -> d.donanteId().equals(donante)).toList();
    }

    @Test
    void cadaDonacionTieneUnIdPropioYFijo() {
        Set<UUID> ids = DatosDemo.HISTORIA.stream().map(DatosDemo.DonacionDemo::id).collect(Collectors.toSet());
        assertThat(ids).hasSize(DatosDemo.HISTORIA.size())
                .contains(DatosDemo.DONACION_HISTORICA_1, DatosDemo.DONACION_HISTORICA_2);
    }

    @Test
    void anaDonaCincoMesesSeguidosEnVariasCategorias() {
        Set<YearMonth> meses = de(DatosDemo.DONANTE_ANA).stream()
                .map(d -> YearMonth.from(d.registradaEn(reloj).atZone(zona))).collect(Collectors.toSet());
        assertThat(meses).contains(YearMonth.of(2026, 7), YearMonth.of(2026, 8), YearMonth.of(2026, 9),
                YearMonth.of(2026, 10), YearMonth.of(2026, 11));
        assertThat(de(DatosDemo.DONANTE_ANA).stream().map(DatosDemo.DonacionDemo::categoria).distinct().count())
                .isGreaterThanOrEqualTo(3);
    }

    @Test
    void lasEntregadasTienenEntidadYSeEntreganDespuesDeRegistrarse() {
        DatosDemo.HISTORIA.stream().filter(DatosDemo.DonacionDemo::entregada).forEach(d -> {
            assertThat(d.entregadaA()).isNotNull();
            assertThat(d.entregadaEn(reloj)).isAfter(d.registradaEn(reloj)).isBefore(reloj.instant());
        });
        // Las del último mes alimentan la portada pública ("El último mes").
        assertThat(DatosDemo.HISTORIA.stream().filter(DatosDemo.DonacionDemo::entregada)
                .filter(d -> d.entregadaEn(reloj).isAfter(reloj.instant().minusSeconds(30 * 86_400L))).count())
                .isGreaterThanOrEqualTo(2);
    }

    @Test
    void quedanDonacionesEnDepositoParaProbarLaAsignacion() {
        List<DatosDemo.DonacionDemo> enDeposito = DatosDemo.HISTORIA.stream()
                .filter(d -> !d.entregada() && !d.vencida()).toList();
        assertThat(enDeposito).hasSizeGreaterThanOrEqualTo(10);
        assertThat(enDeposito).allSatisfy(d -> {
            assertThat(d.registradaEn(reloj)).isBetween(reloj.instant().minusSeconds(21 * 86_400L), reloj.instant());
            if (d.venceEnMeses() != null) {
                assertThat(d.venceEnMeses()).isPositive();
            }
        });
    }

    // ---- Entrega final: volumen medio para que paneles, gráficos, ranking y mapa se vean con datos reales.

    @Test
    void hayVolumenMedioDeDatos() {
        assertThat(DatosDemo.DONANTES).hasSizeGreaterThanOrEqualTo(10);
        assertThat(DatosDemo.ENTIDADES).hasSizeGreaterThanOrEqualTo(8);
        assertThat(DatosDemo.HISTORIA).hasSizeBetween(45, 80);
    }

    @Test
    void lasReferenciasDeLaHistoriaExisten() {
        Set<UUID> donantes = DatosDemo.DONANTES.stream().map(DatosDemo.DonanteDemo::id).collect(Collectors.toSet());
        Set<UUID> entidades = DatosDemo.ENTIDADES.stream().map(DatosDemo.EntidadDemo::id).collect(Collectors.toSet());
        assertThat(DatosDemo.HISTORIA).allSatisfy(d -> assertThat(donantes).contains(d.donanteId()));
        DatosDemo.HISTORIA.stream().filter(DatosDemo.DonacionDemo::entregada)
                .forEach(d -> assertThat(entidades).contains(d.entregadaA()));
        assertThat(donantes).contains(DatosDemo.DONANTE_ANA, DatosDemo.DONANTE_ARCOS);
        assertThat(entidades).contains(DatosDemo.ENTIDAD_ESCUELA, DatosDemo.ENTIDAD_COMEDOR, DatosDemo.ENTIDAD_HOGAR);
    }

    @Test
    void emailsYDocumentosSonUnicos() {
        List<String> emails = new java.util.ArrayList<>();
        DatosDemo.DONANTES.forEach(d -> emails.add(d.email()));
        DatosDemo.ENTIDADES.forEach(e -> emails.add(e.email()));
        assertThat(emails).doesNotHaveDuplicates();
        assertThat(DatosDemo.DONANTES.stream().map(DatosDemo.DonanteDemo::documento).toList()).doesNotHaveDuplicates();
    }

    @Test
    void laHistoriaCubreSeisMesesYTodasLasEntidadesRecibenAlgo() {
        Set<YearMonth> meses = DatosDemo.HISTORIA.stream()
                .map(d -> YearMonth.from(d.registradaEn(reloj).atZone(zona))).collect(Collectors.toSet());
        assertThat(meses).hasSizeGreaterThanOrEqualTo(6);
        Set<UUID> receptoras = DatosDemo.HISTORIA.stream().filter(DatosDemo.DonacionDemo::entregada)
                .map(DatosDemo.DonacionDemo::entregadaA).collect(Collectors.toSet());
        assertThat(receptoras).hasSameSizeAs(DatosDemo.ENTIDADES);
    }

    @Test
    void elPodioDelMesCerradoTieneTresDonantesHumanos() {
        YearMonth anterior = YearMonth.now(reloj).minusMonths(1);
        Set<UUID> humanos = DatosDemo.DONANTES.stream().filter(DatosDemo.DonanteDemo::humana)
                .map(DatosDemo.DonanteDemo::id).collect(Collectors.toSet());
        long activos = DatosDemo.HISTORIA.stream()
                .filter(d -> YearMonth.from(d.registradaEn(reloj).atZone(zona)).equals(anterior))
                .map(DatosDemo.DonacionDemo::donanteId).filter(humanos::contains).distinct().count();
        assertThat(activos).isGreaterThanOrEqualTo(3);
    }

    @Test
    void lasVencidasSonPerecederasYaVencidasQueNuncaSeEntregaron() {
        List<DatosDemo.DonacionDemo> vencidas = DatosDemo.HISTORIA.stream().filter(DatosDemo.DonacionDemo::vencida).toList();
        assertThat(vencidas).hasSizeGreaterThanOrEqualTo(3).allSatisfy(d -> {
            assertThat(d.entregada()).isFalse();
            assertThat(d.venceEnMeses()).isNegative();
            // Venció DESPUÉS de ingresar (nadie acepta algo vencido) y ANTES de hoy.
            assertThat(d.vencimiento(reloj))
                    .isAfter(d.registradaEn(reloj).atZone(zona).toLocalDate())
                    .isBefore(reloj.instant().atZone(zona).toLocalDate());
        });
    }

    /** La demo muestra los dos depósitos, y cada entrega sale del depósito de su camión (misma regla en ambos servicios). */
    @Test
    void lasDonacionesSeRepartenEntreLosDosDepositosSegunElCamion() {
        assertThat(DatosDemo.HISTORIA).extracting(DatosDemo.DonacionDemo::deposito)
                .contains(Deposito.MEDRANO, Deposito.MOZART);
        assertThat(DatosDemo.HISTORIA).allSatisfy(d -> assertThat(d.deposito())
                .isEqualTo(DatosDemo.depositoDelCamion(d.camion())));
        assertThat(DatosDemo.depositoDelCamion(DatosDemo.CAMION_1)).isEqualTo(Deposito.MEDRANO);
        assertThat(DatosDemo.depositoDelCamion(DatosDemo.CAMION_2)).isEqualTo(Deposito.MOZART);
    }

    /**
     * La historia de la presentación: los fideos de Ana se asignan al comedor, los reparte el único chofer demo
     * (camión 1) y por eso tienen que estar en su sede, Medrano. Si cayeran en Mozart, nunca llegarían a su ruta.
     */
    @Test
    void laDonacionDelRecorridoSonLosFideosDeAnaEnDepositoEnLaSedeDelChoferDemo() {
        DatosDemo.DonacionDemo d = DatosDemo.HISTORIA.stream()
                .filter(x -> x.id().equals(DatosDemo.DONACION_RECORRIDO)).findFirst().orElseThrow();
        assertThat(d.donanteId()).isEqualTo(DatosDemo.DONANTE_ANA);
        assertThat(d.subcategoria()).isEqualTo("Fideos secos");
        assertThat(d.entregada() || d.vencida()).isFalse();
        assertThat(d.camion()).isEqualTo(DatosDemo.CAMION_1);
        assertThat(d.deposito()).isEqualTo(Deposito.MEDRANO);
    }

    @Test
    void cadaCamionDemoTieneSuChoferParaQueLasRutasDeLasDosSedesPuedanIniciarse() {
        assertThat(DatosDemo.CHOFERES).extracting(DatosDemo.ChoferDemo::patente)
                .containsExactlyInAnyOrder(DatosDemo.CAMION_1_PATENTE, DatosDemo.CAMION_2_PATENTE);
        assertThat(DatosDemo.CHOFERES).extracting(DatosDemo.ChoferDemo::email).doesNotHaveDuplicates()
                .contains(DatosDemo.CHOFER_EMAIL);
        assertThat(DatosDemo.CHOFERES).filteredOn(c -> c.email().equals(DatosDemo.CHOFER_EMAIL))
                .extracting(DatosDemo.ChoferDemo::patente).containsExactly(DatosDemo.CAMION_1_PATENTE);
    }

    /** El recorrido sugerido del README usa las Sillas de Arcos con el chofer de Mozart: si cambian de sede, el README miente. */
    @Test
    void lasSillasDelRecorridoDelReadmeEsperanEnMozart() {
        DatosDemo.DonacionDemo sillas = DatosDemo.HISTORIA.stream()
                .filter(d -> d.id().equals(UUID.fromString("00000000-0000-0000-0000-0000000f0013"))).findFirst().orElseThrow();
        assertThat(sillas.donanteId()).isEqualTo(DatosDemo.DONANTE_ARCOS);
        assertThat(sillas.entregada() || sillas.vencida()).isFalse();
        assertThat(sillas.deposito()).isEqualTo(Deposito.MOZART);
    }
}
