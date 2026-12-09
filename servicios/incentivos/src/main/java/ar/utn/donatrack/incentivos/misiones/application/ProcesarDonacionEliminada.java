package ar.utn.donatrack.incentivos.misiones.application;

import ar.utn.donatrack.contratos.eventos.EventosDonaciones;
import ar.utn.donatrack.incentivos.actividad.domain.ActividadRepositorio;

/**
 * Una donación borrada en Donaciones deja de contar en las métricas del donante (totales, bienes y evolución), que se
 * calculan desde la actividad registrada. Las insignias ya otorgadas, y con ellas el ranking (que cuenta misiones
 * cumplidas), se conservan: el aviso de logro ya salió y quitarlas sería una decisión aparte.
 * Idempotente: borrar lo que ya no está no hace nada.
 */
public class ProcesarDonacionEliminada {

    private final ActividadRepositorio actividades;

    public ProcesarDonacionEliminada(ActividadRepositorio actividades) {
        this.actividades = actividades;
    }

    public void ejecutar(EventosDonaciones.DonacionEliminada e) {
        if (actividades.buscar(e.donacionId()).isPresent()) {
            actividades.eliminar(e.donacionId());
        }
    }
}
