package ar.utn.donatrack.contratos.demo;

import ar.utn.donatrack.contratos.demo.DatosDemo.PosicionDemo;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Dónde está cada camión en camino de la demo: sale de su sede y llega a la entidad el 15/12. Mientras tanto
 * circula por su zona, que avanza por el camino en tiempo real; al llegar se queda en la puerta, quieto, hasta que
 * la entidad confirme la recepción.
 * <p>
 * La posición es una función del instante, sin estado: la siembra de Logística la usa para el recorrido inicial
 * y el simulador del perfil local para los reportes siguientes, así dibujan el mismo camino y un reinicio no lo
 * hace saltar. Va en línea recta y en círculos: no hay un servicio de calles. Es una simulación para la demo.
 */
public final class ViajesDemo {

    static final int PUNTOS_SEMBRADOS = 24;

    /** Un viaje de punta a punta: de la sede a la entidad. */
    public record Tramo(double latOrigen, double lonOrigen, double latDestino, double lonDestino,
                        Instant salida, Instant llegada) {
    }

    /** Qué parte del viaje lleva hecha, de 0 (en la sede) a 1 (en la entidad). */
    public static double avance(Tramo t, Instant instante) {
        long total = Duration.between(t.salida(), t.llegada()).toMillis();
        if (total <= 0 || !instante.isBefore(t.llegada())) return 1.0;
        long hecho = Duration.between(t.salida(), instante).toMillis();
        return hecho <= 0 ? 0.0 : (double) hecho / total;
    }

    /** Radio y vuelta del circuito por la zona: 1,5 km en 12 minutos, unos 47 km/h. */
    static final double RADIO_KM = 1.5;
    static final long VUELTA_SEGUNDOS = 12 * 60;

    /**
     * En camino, el camión circula por su zona a velocidad de ciudad (se lo ve moverse en cada refresco del mapa)
     * y esa zona avanza en línea recta, en tiempo real, de la sede a la entidad. Antes de salir está en la sede;
     * desde la llegada, en la puerta de la entidad y quieto.
     */
    public static PosicionDemo posicionEn(Tramo t, Instant instante) {
        double f = avance(t, instante);
        if (f >= 1) {
            return new PosicionDemo(t.latDestino(), t.lonDestino(), 0, instante);
        }
        double lat = t.latOrigen() + (t.latDestino() - t.latOrigen()) * f;
        double lon = t.lonOrigen() + (t.lonDestino() - t.lonOrigen()) * f;
        if (f <= 0) {
            return new PosicionDemo(lat, lon, 0, instante);
        }
        // Cada camión arranca la vuelta en otro punto, para que no giren todos sincronizados.
        double fase = Math.floorMod(java.util.Objects.hash(t.latDestino(), t.lonDestino(), t.salida()), 360) * Math.PI / 180;
        double angulo = fase + 2 * Math.PI * (instante.toEpochMilli() % (VUELTA_SEGUNDOS * 1000)) / (VUELTA_SEGUNDOS * 1000.0);
        double dLat = RADIO_KM / 110.57 * Math.sin(angulo);
        double dLon = RADIO_KM / (111.32 * Math.cos(Math.toRadians(lat))) * Math.cos(angulo);
        double velocidad = 2 * Math.PI * RADIO_KM / (VUELTA_SEGUNDOS / 3600.0);
        return new PosicionDemo(lat + dLat, lon + dLon, Math.round(velocidad), instante);
    }

    /** Lo que ya recorrió hasta {@code ahora}: desde la salida, en puntos parejos, el último de hace unos segundos. */
    public static List<PosicionDemo> recorrido(Tramo t, Instant ahora) {
        Instant ultimo = ahora.minusSeconds(20);
        if (!ultimo.isAfter(t.salida())) {
            return List.of(posicionEn(t, t.salida()));
        }
        long total = Duration.between(t.salida(), ultimo).toMillis();
        int puntos = (int) Math.min(PUNTOS_SEMBRADOS, Math.max(2, total / 1000));
        List<PosicionDemo> recorrido = new ArrayList<>();
        for (int i = 0; i < puntos; i++) {
            recorrido.add(posicionEn(t, t.salida().plusMillis(total * i / (puntos - 1))));
        }
        return List.copyOf(recorrido);
    }

    private ViajesDemo() {
    }
}
