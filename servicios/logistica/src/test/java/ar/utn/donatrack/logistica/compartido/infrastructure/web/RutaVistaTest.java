package ar.utn.donatrack.logistica.compartido.infrastructure.web;

import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.logistica.entregas.domain.DetalleDonacion;
import ar.utn.donatrack.logistica.entregas.domain.Destino;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.flota.domain.Camion;
import ar.utn.donatrack.logistica.rutas.domain.Parada;
import ar.utn.donatrack.logistica.rutas.domain.Ruta;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** El chofer simula el recorrido desde la sede de la que sale la ruta: la vista tiene que decir cuál es y dónde queda. */
class RutaVistaTest {

    private final Instant ahora = Instant.parse("2026-11-24T12:00:00Z");

    @Test
    void laRutaInformaLaSedeDeSalidaConSuUbicacion() {
        Entrega e = Entrega.nueva(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Ana", UUID.randomUUID(),
                new Destino("Escuela", "x", -34.66, -58.47), new DetalleDonacion("Sillas", "Sillas", 1, "u"), 1, 1,
                Deposito.MOZART, ahora);
        Ruta r = Ruta.planificar(UUID.randomUUID(), LocalDate.of(2026, 11, 24),
                Camion.registrar(UUID.randomUUID(), "AF456DE", 20, 3, 3500, Deposito.MOZART),
                List.of(Parada.de(1, e.entidadId(), e.destino(), List.of(e))), ahora);

        Vistas.DepositoVista salida = Vistas.RutaVista.de(r).deposito();

        assertThat(salida.codigo()).isEqualTo("MOZART");
        assertThat(salida.latitud()).isEqualTo(Deposito.MOZART.latitud());
        assertThat(salida.longitud()).isEqualTo(Deposito.MOZART.longitud());
    }
}
