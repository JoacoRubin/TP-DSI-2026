package ar.utn.donatrack.donaciones.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.donaciones.donaciones.domain.Bien;
import ar.utn.donatrack.donaciones.donaciones.domain.CambioEstado;
import ar.utn.donatrack.donaciones.donaciones.domain.Donacion;
import ar.utn.donatrack.donaciones.donaciones.domain.EstadoDonacion;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** La traducción de cada donación "en curso" de la demo a una Donación con un historial posible. */
class DonacionesEnCursoDemoTest {

    static final List<EnCursoDemo> EN_CURSO = ar.utn.donatrack.contratos.demo.DatosDemo.EN_CURSO;

    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-09T15:00:00Z"), ZoneId.of("America/Argentina/Buenos_Aires"));

    private Donacion sembrar(EnCursoDemo e) {
        Bien bien = new Bien(e.donacion().bien(), e.donacion().cantidad(), "demo.png");
        return SembradorDatosDemo.enCurso(e, bien, null, reloj);
    }

    @ParameterizedTest
    @FieldSource("EN_CURSO")
    void quedaEnElEstadoDeSuEtapaConUnHistorialQueRespetaLasTransiciones(EnCursoDemo e) {
        Donacion d = sembrar(e);

        assertThat(d.id()).isEqualTo(e.donacion().id());
        assertThat(d.estado()).isEqualTo(EstadoDonacion.valueOf(e.etapa().estadoDonacion()));
        assertThat(d.deposito()).isEqualTo(e.deposito());
        if (e.etapa() == Etapa.EN_CAMINO) {
            // Salió de la sede cuando salió el camión, igual que en Logística.
            assertThat(d.historial()).filteredOn(c -> c.hasta() == EstadoDonacion.EN_TRASLADO).singleElement()
                    .satisfies(c -> assertThat(c.fecha()).isEqualTo(e.salida(reloj)));
        }

        List<CambioEstado> h = d.historial();
        assertThat(h.get(0).desde()).isNull();
        assertThat(h.get(0).hasta()).isEqualTo(EstadoDonacion.EN_DEPOSITO);
        for (int i = 1; i < h.size(); i++) {
            CambioEstado c = h.get(i);
            assertThat(c.desde()).isEqualTo(h.get(i - 1).hasta());
            assertThat(c.desde().siguientes()).as("%s -> %s", c.desde(), c.hasta()).contains(c.hasta());
            assertThat(c.fecha()).isAfter(h.get(i - 1).fecha());
        }
        assertThat(h.get(h.size() - 1).hasta()).isEqualTo(d.estado());
        assertThat(h.get(h.size() - 1).fecha()).isBefore(reloj.instant());
    }

    @ParameterizedTest
    @FieldSource("EN_CURSO")
    void laEntidadQuedaAsignadaSalvoQueLaDonacionHayaVueltoAlDeposito(EnCursoDemo e) {
        Donacion d = sembrar(e);
        if (e.etapa() == Etapa.CANCELADA) {
            assertThat(d.entidadId()).isNull();
        } else {
            assertThat(d.entidadId()).isEqualTo(e.destino());
        }
        if (e.etapa() == Etapa.EN_CAMINO) {
            assertThat(d.patenteEntrega()).isEqualTo(e.patente());
        }
        assertThat(d.entregadaEn()).isNull();
    }
}
