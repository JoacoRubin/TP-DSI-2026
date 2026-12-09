package ar.utn.donatrack.donaciones.donaciones.application;

import ar.utn.donatrack.contratos.eventos.EventosDonaciones;
import ar.utn.donatrack.donaciones.compartido.application.PublicadorEventos;
import ar.utn.donatrack.contratos.errores.RecursoNoEncontradoException;
import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import ar.utn.donatrack.donaciones.asignacion.domain.ResultadoMatchmakingRepositorio;
import ar.utn.donatrack.donaciones.donaciones.domain.Donacion;
import ar.utn.donatrack.donaciones.donaciones.domain.DonacionRepositorio;

import java.time.Clock;
import java.util.UUID;

/** Sólo para corregir cargas erróneas: una donación con historia no se borra, se audita. */
public class EliminarDonacion {

    private final DonacionRepositorio donaciones;
    private final ResultadoMatchmakingRepositorio resultados;
    private final PublicadorEventos eventos;
    private final Clock reloj;

    public EliminarDonacion(DonacionRepositorio donaciones, ResultadoMatchmakingRepositorio resultados,
                            PublicadorEventos eventos, Clock reloj) {
        this.donaciones = donaciones;
        this.resultados = resultados;
        this.eventos = eventos;
        this.reloj = reloj;
    }

    public void ejecutar(UUID id) {
        Donacion d = donaciones.buscar(id).orElseThrow(() -> new RecursoNoEncontradoException("Donación", id));
        if (!d.puedeEliminarse()) {
            throw new ReglaDeNegocioException("Sólo pueden eliminarse donaciones que nunca salieron del depósito: ésta ya "
                    + "tuvo movimientos y queda registrada en su historial");
        }
        resultados.eliminarDeDonacion(id);
        donaciones.eliminar(id);
        // Incentivos la había contado al registrarse: sin este aviso seguía sumando en sus métricas.
        eventos.donacionEliminada(new EventosDonaciones.DonacionEliminada(id, d.donanteId(), reloj.instant()));
    }
}
