package ar.utn.donatrack.donaciones.donaciones.application;

import ar.utn.donatrack.contratos.eventos.EventosDonaciones;
import ar.utn.donatrack.donaciones.EnMemoria;
import ar.utn.donatrack.donaciones.donaciones.domain.Donacion;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;

import static ar.utn.donatrack.donaciones.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría: una donación borrada seguía sumando en las métricas del donante en Incentivos. */
class EliminarDonacionTest {

    private final EnMemoria.Donaciones donaciones = new EnMemoria.Donaciones();
    private final EnMemoria.EventosFalsos eventos = new EnMemoria.EventosFalsos();
    private final EliminarDonacion eliminar = new EliminarDonacion(donaciones, new EnMemoria.Resultados(), eventos,
            Clock.fixed(AHORA, ZoneOffset.UTC));

    @Test
    void alBorrarUnaDonacionSeLeAvisaAIncentivos() {
        Donacion d = donacion(SILLAS, "Silla", 6);
        donaciones.guardar(d);

        eliminar.ejecutar(d.id());

        assertThat(donaciones.buscar(d.id())).isEmpty();
        assertThat(eventos.publicados).containsExactly(new EventosDonaciones.DonacionEliminada(d.id(), d.donanteId(), AHORA));
    }
}
