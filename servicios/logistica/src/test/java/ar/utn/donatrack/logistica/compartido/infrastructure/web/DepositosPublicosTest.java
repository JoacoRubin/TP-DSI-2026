package ar.utn.donatrack.logistica.compartido.infrastructure.web;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** La página principal y los formularios del admin leen los depósitos de acá: un solo catálogo para todo el sistema. */
class DepositosPublicosTest {

    @Test
    void publicaLosDosDepositosConSuUbicacion() {
        assertThat(Vistas.DepositoVista.todos())
                .extracting(Vistas.DepositoVista::codigo, Vistas.DepositoVista::nombre, Vistas.DepositoVista::barrio)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("MEDRANO", "Medrano 951", "Almagro"),
                        org.assertj.core.groups.Tuple.tuple("MOZART", "Campus Mozart 2300", "Villa Lugano"));
        assertThat(Vistas.DepositoVista.todos()).allSatisfy(d -> {
            assertThat(d.direccion()).isNotBlank();
            assertThat(d.latitud()).isBetween(-35.0, -34.0);
            assertThat(d.longitud()).isBetween(-59.0, -58.0);
        });
    }
}
