package ar.utn.donatrack.donaciones.asignacion.domain;

import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

/** Auditoría H-11: con NaN las comparaciones dan false y los pesos pasaban, dejando todos los puntajes en NaN. */
class PesosSemanticosTest {

    @Test
    void pesosNoNumericosOInfinitosSeRechazan() {
        assertThatThrownBy(() -> new PesosSemanticos(Double.NaN, Double.NaN, Double.NaN)).isInstanceOf(ReglaDeNegocioException.class);
        assertThatThrownBy(() -> new PesosSemanticos(0.5, 0.5, Double.NaN)).isInstanceOf(ReglaDeNegocioException.class);
        assertThatThrownBy(() -> new PesosSemanticos(Double.POSITIVE_INFINITY, 0, 0)).isInstanceOf(ReglaDeNegocioException.class);
    }

    @Test
    void pesosValidosPasan() {
        assertThatCode(() -> new PesosSemanticos(0.4, 0.4, 0.2)).doesNotThrowAnyException();
    }
}
