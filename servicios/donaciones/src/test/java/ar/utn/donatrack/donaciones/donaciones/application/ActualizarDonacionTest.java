package ar.utn.donatrack.donaciones.donaciones.application;

import ar.utn.donatrack.donaciones.EnMemoria;
import ar.utn.donatrack.donaciones.donaciones.domain.Donacion;
import org.junit.jupiter.api.Test;

import static ar.utn.donatrack.donaciones.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría B-04: PATCH /api/donaciones/{id} con {} borraba la descripción en vez de no cambiar nada. */
class ActualizarDonacionTest {

    private final EnMemoria.Donaciones donaciones = new EnMemoria.Donaciones();
    private final ActualizarDonacion actualizar = new ActualizarDonacion(donaciones);

    private Donacion conDescripcion(String texto) {
        Donacion d = donacion(SILLAS, "Silla", 6);
        d.actualizarDescripcion(texto);
        donaciones.guardar(d);
        return d;
    }

    @Test
    void unPatchSinDescripcionNoLaCambia() {
        Donacion d = conDescripcion("Sillas de la escuela 12");

        assertThat(actualizar.ejecutar(d.id(), null).descripcionGeneral()).isEqualTo("Sillas de la escuela 12");
    }

    @Test
    void unaDescripcionVaciaLaBorra() {
        Donacion d = conDescripcion("Sillas de la escuela 12");

        assertThat(actualizar.ejecutar(d.id(), "  ").descripcionGeneral()).isNull();
    }
}
