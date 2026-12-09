package ar.utn.donatrack.donaciones.donaciones.application;

import ar.utn.donatrack.contratos.eventos.EventosDonaciones;
import ar.utn.donatrack.contratos.eventos.EventosLogistica;
import ar.utn.donatrack.donaciones.EnMemoria;
import ar.utn.donatrack.donaciones.donaciones.domain.Donacion;
import ar.utn.donatrack.donaciones.donaciones.domain.EstadoDonacion;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;

import static ar.utn.donatrack.donaciones.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auditoría: si se perdía el "RutaIniciada", el "EntregaRealizada" que llegaba después se descartaba en silencio y la
 * donación quedaba trabada en "Lista para entregar" aunque la entidad ya la hubiera recibido.
 */
class RegistrarEntregaRealizadaTest {

    private final EnMemoria.Donaciones donaciones = new EnMemoria.Donaciones();
    private final EnMemoria.EventosFalsos eventos = new EnMemoria.EventosFalsos();
    private final RegistrarEntregaRealizada registrar = new RegistrarEntregaRealizada(donaciones,
            new EnMemoria.Necesidades(), new EnMemoria.Donantes(), new EnMemoria.Entidades(),
            new EnMemoria.NotificadorFalso(), eventos, Clock.fixed(AHORA, ZoneId.of("America/Argentina/Buenos_Aires")));

    private Donacion asignada() {
        Donacion d = donacion(SILLAS, "Silla", 6);
        d.asignarA(UUID.randomUUID(), UUID.randomUUID(), "admin", AHORA);
        donaciones.guardar(d);
        return d;
    }

    private EventosLogistica.EntregaRealizada recibida(Donacion d) {
        return new EventosLogistica.EntregaRealizada(UUID.randomUUID(), d.id(), "AE123BC", AHORA);
    }

    @Test
    void siSePerdioElInicioDeRutaLaRecepcionConfirmadaLoImplica() {
        Donacion d = asignada();
        d.marcarListaParaEntregar(AHORA);
        donaciones.guardar(d);

        registrar.ejecutar(recibida(d));

        Donacion actual = donaciones.buscar(d.id()).orElseThrow();
        assertThat(actual.estado()).isEqualTo(EstadoDonacion.ENTREGADA);
        assertThat(actual.patenteEntrega()).isEqualTo("AE123BC");
        assertThat(eventos.publicados).singleElement().isInstanceOf(EventosDonaciones.DonacionEntregada.class);
    }

    @Test
    void tambienSiSePerdieronLaPlanificacionYElInicio() {
        Donacion d = asignada();

        registrar.ejecutar(recibida(d));

        assertThat(donaciones.buscar(d.id()).orElseThrow().estado()).isEqualTo(EstadoDonacion.ENTREGADA);
    }

    @Test
    void unEventoRepetidoNoVuelveAEntregar() {
        Donacion d = asignada();
        registrar.ejecutar(recibida(d));
        registrar.ejecutar(recibida(d));

        assertThat(eventos.publicados).hasSize(1);
    }
}
