package ar.utn.donatrack.logistica.flota.application;

import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.contratos.errores.RecursoNoEncontradoException;
import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import ar.utn.donatrack.logistica.flota.domain.Camion;
import ar.utn.donatrack.logistica.flota.domain.CamionRepositorio;

import java.util.List;
import java.util.UUID;

/**
 * ABM de camiones. Agrupado en una clase porque son operaciones CRUD triviales sin
 * orquestación: separarlas en 4 casos de uso no agregaría claridad (YAGNI).
 */
public class GestionarFlota {

    private final CamionRepositorio camiones;

    public GestionarFlota(CamionRepositorio camiones) {
        this.camiones = camiones;
    }

    public Camion registrar(String patente, double volumenM3, double alturaM, double cargaKg, Deposito deposito) {
        String normalizada = Camion.normalizarPatente(patente);
        if (camiones.buscarPorPatente(normalizada).isPresent()) {
            throw new ReglaDeNegocioException("Ya existe un camión con patente " + normalizada);
        }
        Camion c = Camion.registrar(UUID.randomUUID(), normalizada, volumenM3, alturaM, cargaKg,
                Deposito.oHistorico(deposito));
        camiones.guardar(c);
        return c;
    }

    /**
     * {@code deposito} o {@code activo} null dejan el camión como está (antes, sin "activo" se reactivaba uno dado
     * de baja). La patente identifica al camión: otra distinta es un error, no se ignora.
     */
    public Camion actualizar(UUID id, String patente, double volumenM3, double alturaM, double cargaKg, Boolean activo,
                             Deposito deposito) {
        Camion c = buscar(id);
        if (patente != null && !Camion.normalizarPatente(patente).equals(c.patente())) {
            throw new ReglaDeNegocioException("La patente de un camión no se puede cambiar: registrá otro camión con "
                    + Camion.normalizarPatente(patente));
        }
        c.actualizar(volumenM3, alturaM, cargaKg);
        if (deposito != null) {
            c.asignarADeposito(deposito);
        }
        if (Boolean.TRUE.equals(activo)) {
            c.reactivar();
        } else if (Boolean.FALSE.equals(activo)) {
            c.darDeBaja();
        }
        camiones.guardar(c);
        return c;
    }

    public void darDeBaja(UUID id) {
        Camion c = buscar(id);
        c.darDeBaja();
        camiones.guardar(c);
    }

    public List<Camion> listar() {
        return camiones.todos();
    }

    public Camion buscar(UUID id) {
        return camiones.buscar(id).orElseThrow(() -> new RecursoNoEncontradoException("Camión", id));
    }
}
