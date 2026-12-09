package ar.utn.donatrack.incentivos.ranking.application;

import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import ar.utn.donatrack.incentivos.misiones.domain.InsigniaObtenida;
import ar.utn.donatrack.incentivos.misiones.domain.PerfilDonante;
import ar.utn.donatrack.incentivos.misiones.domain.Repositorios;
import ar.utn.donatrack.incentivos.ranking.domain.RankingMensual;
import ar.utn.donatrack.incentivos.ranking.domain.RankingRepositorio;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Informe de pruebas (problema 1): generar el ranking de 2030-01 lo dejaba primero en el historial y el
 * podio público de la portada pasaba a mostrar ese ranking vacío.
 */
class RankingsPeriodoTest {

    private final Clock reloj = Clock.fixed(Instant.parse("2026-11-24T15:00:00Z"), ZoneId.of("America/Argentina/Buenos_Aires"));
    private final List<RankingMensual> guardados = new ArrayList<>();

    private final RankingRepositorio repo = new RankingRepositorio() {
        public void guardar(RankingMensual r) { guardados.removeIf(g -> g.id().equals(r.id())); guardados.add(r); }
        public Optional<RankingMensual> buscar(String id) { return guardados.stream().filter(g -> g.id().equals(id)).findFirst(); }
        public List<RankingMensual> historial() { // como la base: el período más nuevo primero
            return guardados.stream().sorted(Comparator.comparing(RankingMensual::periodo).reversed()).toList();
        }
    };
    private final Repositorios.InsigniaRepositorio insignias = new Repositorios.InsigniaRepositorio() {
        public List<InsigniaObtenida> deDonante(UUID d) { return List.of(); }
        public List<InsigniaObtenida> obtenidasEntre(Instant desde, Instant hasta) { return List.of(); }
        public void guardarTodas(List<InsigniaObtenida> i) { }
    };
    private final Repositorios.PerfilRepositorio perfiles = new Repositorios.PerfilRepositorio() {
        public Optional<PerfilDonante> buscar(UUID id) { return Optional.empty(); }
        public List<PerfilDonante> buscarTodos(List<UUID> ids) { return List.of(); }
        public void guardar(PerfilDonante p) { }
    };
    private final Rankings rankings = new Rankings(repo, insignias, perfiles, reloj);

    @Test
    void noSeGeneraElRankingDeUnMesQueTodaviaNoEmpezo() {
        assertThatThrownBy(() -> rankings.generar(YearMonth.of(2030, 1)))
                .isInstanceOf(ReglaDeNegocioException.class);
        assertThatThrownBy(() -> rankings.generar(YearMonth.of(2026, 12)))
                .isInstanceOf(ReglaDeNegocioException.class);
        assertThat(guardados).isEmpty();
    }

    /** Auditoría M-07: se podía persistir el ranking de cualquier mes antiguo (p. ej. 0001-01). */
    @Test
    void noSeGeneraElRankingDeAntesDeQueExistieraDonaTrack() {
        assertThatThrownBy(() -> rankings.generar(YearMonth.of(1, 1))).isInstanceOf(ReglaDeNegocioException.class)
                .hasMessageContaining("2026-01");
        assertThatThrownBy(() -> rankings.generar(YearMonth.of(2025, 12))).isInstanceOf(ReglaDeNegocioException.class);
        rankings.generar(YearMonth.of(2026, 1));
        assertThat(guardados).extracting(RankingMensual::periodo).containsExactly(YearMonth.of(2026, 1));
    }

    @Test
    void elMesEnCursoYLosAnterioresSiSePuedenGenerar() {
        rankings.generar(YearMonth.of(2026, 11));
        rankings.generar(YearMonth.of(2026, 10));
        assertThat(guardados).extracting(RankingMensual::periodo)
                .containsExactlyInAnyOrder(YearMonth.of(2026, 11), YearMonth.of(2026, 10));
    }

    @Test
    void elPodioMuestraElUltimoMesCerradoAunqueHayaRankingsPosteriores() {
        rankings.generar(YearMonth.of(2026, 10));
        rankings.generar(YearMonth.of(2026, 11)); // mes en curso: todavía no está cerrado
        // Un ranking futuro que haya quedado guardado de antes (p. ej. por la versión sin validación).
        repo.guardar(new RankingMensual(RankingMensual.idDe(YearMonth.of(2030, 1)), 2030, 1, List.of(), reloj.instant()));

        assertThat(rankings.destacado().periodo()).isEqualTo(YearMonth.of(2026, 10));
    }
}
