package ar.utn.donatrack.donaciones.donaciones.application;

import ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException;
import ar.utn.donatrack.contratos.errores.RecursoNoEncontradoException;
import ar.utn.donatrack.donaciones.compartido.application.Solicitante;
import ar.utn.donatrack.donaciones.compartido.domain.Pagina;
import ar.utn.donatrack.donaciones.donaciones.domain.Donacion;
import ar.utn.donatrack.donaciones.donaciones.domain.DonacionRepositorio;
import ar.utn.donatrack.donaciones.donaciones.domain.FiltroDonaciones;

import java.util.UUID;

/** Cada actor ve sólo lo suyo: el filtro se fuerza según quién consulta. */
public class ConsultasDonaciones {

    private final DonacionRepositorio donaciones;

    public ConsultasDonaciones(DonacionRepositorio donaciones) {
        this.donaciones = donaciones;
    }

    public Pagina<Donacion> buscar(FiltroDonaciones filtro, int pagina, int tamanio, Solicitante s) {
        return donaciones.buscar(acotado(filtro, s), Math.max(pagina, 0), Math.min(Math.max(tamanio, 1), 100) /* página negativa = la primera */);
    }

    /** El filtro que puede usar cada actor: el donante sólo lo que donó, la entidad sólo lo que recibe. */
    static FiltroDonaciones acotado(FiltroDonaciones filtro, Solicitante s) {
        if (s.esAdmin()) {
            return filtro;
        }
        if ("DONANTE".equals(s.rol())) {
            return new FiltroDonaciones(s.referencia(), filtro.entidadId(), filtro.estado(), filtro.categoria(),
                    filtro.subcategoriaId());
        }
        if ("BENEFICIARIA".equals(s.rol())) {
            return new FiltroDonaciones(filtro.donanteId(), s.referencia(), filtro.estado(), filtro.categoria(),
                    filtro.subcategoriaId());
        }
        throw new OperacionNoPermitidaException("No podés consultar donaciones");
    }

    public Donacion detalle(UUID id, Solicitante s) {
        Donacion d = donaciones.buscar(id).orElseThrow(() -> new RecursoNoEncontradoException("Donación", id));
        if (!s.esAdmin() && !s.esDonante(d.donanteId()) && !s.esEntidad(d.entidadId())) {
            throw new OperacionNoPermitidaException("No podés ver esta donación");
        }
        return d;
    }
}
