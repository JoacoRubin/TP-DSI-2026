package ar.utn.donatrack.logistica.compartido.infrastructure.integraciones;

import io.micrometer.observation.ObservationRegistry;
import ar.utn.donatrack.logistica.rutas.application.PlanificadorRutas;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Contrato con el proveedor externo: POST del lote + URL de callback y un token secreto que el
 * proveedor debe devolver en el header {@code X-Callback-Token} (autentica la respuesta).
 */
public class PlanificadorRutasRest implements PlanificadorRutas {

    private final RestClient cliente;
    private final String urlCallback;
    private final String tokenCallback;

    public PlanificadorRutasRest(String urlPlanificador, String urlCallback, String tokenCallback,
                                 ObservationRegistry observaciones) {
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(java.net.http.HttpClient.newBuilder()
                .version(java.net.http.HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build());
        f.setReadTimeout(Duration.ofSeconds(10));
        this.cliente = RestClient.builder().observationRegistry(observaciones).baseUrl(urlPlanificador).requestFactory(f).build();
        this.urlCallback = urlCallback;
        this.tokenCallback = tokenCallback;
    }

    record Solicitud(UUID solicitudId, Ubicacion deposito, List<CamionDisponible> camiones,
                     List<EntregaAPlanificar> entregas, String callbackUrl, String callbackToken) {
    }

    @Override
    public void solicitar(Pedido p) {
        cliente.post().uri("/api/planificaciones")
                .body(new Solicitud(p.solicitudId(), p.deposito(), p.camiones(), p.entregas(), urlCallback, tokenCallback))
                .retrieve()
                .toBodilessEntity();
    }
}
