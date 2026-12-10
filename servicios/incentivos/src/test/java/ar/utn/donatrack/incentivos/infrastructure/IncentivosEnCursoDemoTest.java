package ar.utn.donatrack.incentivos.infrastructure;

import ar.utn.donatrack.contratos.demo.DatosDemo.DonacionDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static ar.utn.donatrack.contratos.demo.DatosDemo.*;
import static org.assertj.core.api.Assertions.assertThat;

/** El panel del donante cuenta lo mismo que su listado: también las donaciones "en curso" de la demo. */
class IncentivosEnCursoDemoTest {

    @Test
    void lasDonacionesDeUnDonanteIncluyenLasQueEstanEnCursoSinMarcarlasComoEntregadas() {
        EnCursoDemo enCamino = EN_CURSO.get(0);
        List<DonacionDemo> deMartin = SembradorDatosDemo.donacionesDe(enCamino.donacion().donanteId());

        assertThat(deMartin).contains(enCamino.donacion());
        assertThat(deMartin).containsAll(HISTORIA.stream()
                .filter(d -> d.donanteId().equals(enCamino.donacion().donanteId())).toList());
        assertThat(deMartin).filteredOn(d -> EN_CURSO.stream().anyMatch(e -> e.donacion().equals(d)))
                .noneMatch(DonacionDemo::entregada);
    }

    @Test
    void anaNoTieneDonacionesEnCurso() {
        assertThat(SembradorDatosDemo.donacionesDe(DONANTE_ANA))
                .containsExactlyElementsOf(HISTORIA.stream().filter(d -> d.donanteId().equals(DONANTE_ANA)).toList());
    }
}
