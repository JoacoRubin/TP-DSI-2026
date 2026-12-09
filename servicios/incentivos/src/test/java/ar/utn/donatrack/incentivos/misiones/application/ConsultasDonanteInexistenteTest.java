package ar.utn.donatrack.incentivos.misiones.application;

import ar.utn.donatrack.contratos.errores.RecursoNoEncontradoException;
import ar.utn.donatrack.incentivos.misiones.domain.Repositorios;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Auditoría B-18: insignias y misiones de un donante inexistente daban 200 [] mientras /metricas daba 404. */
class ConsultasDonanteInexistenteTest {

    private final Repositorios.PerfilRepositorio perfiles = mock(Repositorios.PerfilRepositorio.class);
    private final ConsultasIncentivos consultas = new ConsultasIncentivos(perfiles, mock(Repositorios.InsigniaRepositorio.class),
            null, null, null, Clock.systemUTC());

    @Test
    void insigniasYMisionesDeUnDonanteInexistenteSonUn404() {
        when(perfiles.buscar(any())).thenReturn(Optional.empty());
        UUID nadie = UUID.randomUUID();

        assertThatThrownBy(() -> consultas.insignias(nadie)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> consultas.misionesCompletadas(nadie)).isInstanceOf(RecursoNoEncontradoException.class);
    }
}
