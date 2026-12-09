package ar.utn.donatrack.logistica.compartido.infrastructure.web;

import ar.utn.donatrack.contratos.depositos.Deposito;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría H-04: POST /api/entregas con {} daba 500 (NullPointerException al crear la Entrega). */
class EntregaRequestTest {

    @Test
    void sinDonacionNiEntidadElPedidoNoEsValido() {
        var vacio = new LogisticaController.EntregaRequest(null, null, null, null, null, null, 0, 0, null, null, 0, null, 0, 0, null);

        var campos = Validation.buildDefaultValidatorFactory().getValidator().validate(vacio).stream()
                .map(v -> v.getPropertyPath().toString()).toList();

        assertThat(campos).containsExactlyInAnyOrder("donacionId", "entidadId");
    }

    @Test
    void unPedidoCompletoSeTraduceAlComandoSinPerderDatos() {
        UUID donacion = UUID.randomUUID(), donante = UUID.randomUUID(), entidad = UUID.randomUUID();
        var r = new LogisticaController.EntregaRequest(donacion, donante, "Ana", entidad, "Comedor", "Av. Siempreviva 742",
                -34.6, -58.4, "Fideos", "Alimentos", 10, "paquetes", 5.0, 0.2, Deposito.MOZART);

        var c = r.aComando();

        assertThat(c.donacionId()).isEqualTo(donacion);
        assertThat(c.entidadId()).isEqualTo(entidad);
        assertThat(c.latitud()).isEqualTo(-34.6);
        assertThat(c.cantidad()).isEqualTo(10);
        assertThat(c.deposito()).isEqualTo(Deposito.MOZART);
    }
}
