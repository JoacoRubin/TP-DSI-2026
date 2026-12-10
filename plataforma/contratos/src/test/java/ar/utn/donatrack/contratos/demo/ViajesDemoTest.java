package ar.utn.donatrack.contratos.demo;

import ar.utn.donatrack.contratos.demo.DatosDemo.PosicionDemo;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Dónde está un camión de la demo en cada momento de su viaje: sale de su sede y llega a la entidad en tiempo
 * real (el 15/12). Es una función del instante, así la siembra y el simulador de Logística dibujan el mismo
 * camino y un reinicio no lo hace saltar.
 */
class ViajesDemoTest {

    private static final Instant SALIDA = Instant.parse("2026-12-10T09:00:00Z");
    private static final Instant LLEGADA = Instant.parse("2026-12-15T15:00:00Z");
    private static final ViajesDemo.Tramo TRAMO = new ViajesDemo.Tramo(-34.6596, -58.4680, -34.9205, -57.9536, SALIDA, LLEGADA);

    @Test
    void alSalirEstaEnLaSedeYQuieto() {
        PosicionDemo p = ViajesDemo.posicionEn(TRAMO, SALIDA);
        assertThat(p.latitud()).isEqualTo(-34.6596);
        assertThat(p.longitud()).isEqualTo(-58.4680);
        assertThat(p.velocidadKmh()).isZero();
        assertThat(ViajesDemo.avance(TRAMO, SALIDA.minusSeconds(3600))).isZero();
    }

    @Test
    void aMitadDelTiempoAndaPorLaMitadDelCaminoDandoVueltasPorLaZona() {
        Instant mitad = SALIDA.plus(Duration.between(SALIDA, LLEGADA).dividedBy(2));
        double latMedia = (-34.6596 + -34.9205) / 2, lonMedia = (-58.4680 + -57.9536) / 2;
        for (int s = 0; s < 900; s += 37) {
            PosicionDemo p = ViajesDemo.posicionEn(TRAMO, mitad.plusSeconds(s));
            assertThat(km(p.latitud(), p.longitud(), latMedia, lonMedia)).isBetween(0.5, 3.0);
            assertThat(p.velocidadKmh()).isBetween(30.0, 60.0);
        }
        assertThat(ViajesDemo.avance(TRAMO, mitad)).isCloseTo(0.5, within(1e-9));
    }

    @Test
    void alLlegarSeQuedaEnLaPuertaDeLaEntidadEsperandoLaConfirmacion() {
        for (Instant t : List.of(LLEGADA, LLEGADA.plus(Duration.ofDays(2)))) {
            PosicionDemo p = ViajesDemo.posicionEn(TRAMO, t);
            assertThat(p.latitud()).isEqualTo(-34.9205);
            assertThat(p.longitud()).isEqualTo(-57.9536);
            assertThat(p.velocidadKmh()).isZero();
            assertThat(ViajesDemo.avance(TRAMO, t)).isEqualTo(1.0);
        }
    }

    @Test
    void seVeMoverseEntreDosRefrescosDelMapa() {
        Instant t = SALIDA.plus(Duration.ofHours(30));
        PosicionDemo a = ViajesDemo.posicionEn(TRAMO, t);
        PosicionDemo b = ViajesDemo.posicionEn(TRAMO, t.plusSeconds(10));
        assertThat(km(a.latitud(), a.longitud(), b.latitud(), b.longitud())).isBetween(0.05, 0.25);
    }

    private static double km(double lat1, double lon1, double lat2, double lon2) {
        double x = (lon2 - lon1) * Math.cos(Math.toRadians((lat1 + lat2) / 2)) * 111.32;
        return Math.hypot(x, (lat2 - lat1) * 110.57);
    }

    @Test
    void elRecorridoSembradoArrancaEnLaSedeYTerminaHaceInstantes() {
        Instant ahora = SALIDA.plus(Duration.ofHours(20));
        List<PosicionDemo> recorrido = ViajesDemo.recorrido(TRAMO, ahora);

        assertThat(recorrido).hasSizeBetween(2, 24);
        assertThat(recorrido.get(0).registradaEn()).isEqualTo(SALIDA);
        assertThat(recorrido.get(0).latitud()).isEqualTo(-34.6596);
        for (int i = 1; i < recorrido.size(); i++) {
            assertThat(recorrido.get(i).registradaEn()).isAfter(recorrido.get(i - 1).registradaEn());
        }
        PosicionDemo ultima = recorrido.get(recorrido.size() - 1);
        assertThat(ultima.registradaEn()).isBefore(ahora).isAfter(ahora.minusSeconds(60));
        assertThat(ultima).usingRecursiveComparison().isEqualTo(ViajesDemo.posicionEn(TRAMO, ultima.registradaEn()));
    }
}
