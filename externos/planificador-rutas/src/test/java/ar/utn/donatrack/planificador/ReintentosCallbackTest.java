package ar.utn.donatrack.planificador;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auditoría H16: un callback fallido se logueaba y el resultado se perdía; Logística recién se enteraba al vencer
 * la solicitud (2 min). Como un proveedor real, el simulador reintenta las fallas transitorias (5xx, conexión),
 * lo que además ejercita la idempotencia del callback en Logística. Un 4xx no mejora reintentando.
 */
class ReintentosCallbackTest {

    private HttpServer servidor;
    private final AtomicInteger llamadas = new AtomicInteger();

    private String callbackQueResponde(int... estados) throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", intercambio -> {
            int n = llamadas.getAndIncrement();
            intercambio.sendResponseHeaders(estados[Math.min(n, estados.length - 1)], -1);
            intercambio.close();
        });
        servidor.start();
        return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/callback";
    }

    @AfterEach
    void apagar() {
        if (servidor != null) servidor.stop(0);
    }

    private void procesar(String url) {
        new ProcesadorAsincronico(0, 4, 10, RestClient.builder()).procesar(new PlanificacionesController.Solicitud(
                UUID.randomUUID(), new Algoritmo.Punto(-34.60, -58.38), List.of(), List.of(), url, "token"));
    }

    @Test
    void unaFallaTransitoriaSeReintentaHastaQueLlega() throws Exception {
        procesar(callbackQueResponde(503, 500, 200));

        assertThat(llamadas).hasValue(3);
    }

    @Test
    void noReintentaMasDeLaCuentaSiElReceptorSigueCaido() throws Exception {
        procesar(callbackQueResponde(503));

        assertThat(llamadas).hasValue(4);
    }

    @Test
    void unRechazoDelReceptorNoSeReintenta() throws Exception {
        procesar(callbackQueResponde(401));

        assertThat(llamadas).hasValue(1);
    }
}
