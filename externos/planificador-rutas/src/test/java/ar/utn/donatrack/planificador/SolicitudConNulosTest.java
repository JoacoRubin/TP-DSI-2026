package ar.utn.donatrack.planificador;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auditoría B-21: camiones:[null] o entregas:[null] respondían 202 y fallaban en segundo plano sin hacer el
 * callback, así que Logística quedaba esperando. Se rechaza al validar el pedido.
 */
class SolicitudConNulosTest {

    @Test
    void camionesOEntregasNulosSeRechazanAntesDeAceptar() {
        var s = new PlanificacionesController.Solicitud(UUID.randomUUID(), new Algoritmo.Punto(-34.6, -58.4),
                Arrays.asList((Algoritmo.Camion) null), Arrays.asList((Algoritmo.Entrega) null), "http://localhost/cb", null);

        var campos = Validation.buildDefaultValidatorFactory().getValidator().validate(s).stream()
                .map(v -> v.getPropertyPath().toString()).toList();

        assertThat(campos).anyMatch(c -> c.startsWith("camiones[0]")).anyMatch(c -> c.startsWith("entregas[0]"));
    }
}
