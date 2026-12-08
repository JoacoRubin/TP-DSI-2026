package ar.utn.donatrack.donaciones.donaciones.domain;

import ar.utn.donatrack.contratos.depositos.Deposito;

import java.util.List;
import java.util.UUID;

/** La carga única de todos los bienes que trae una persona donante a uno de los depósitos. */
public record CargaDonacion(UUID donanteId, String descripcionGeneral, List<BienDeclarado> bienes, Deposito deposito) {

    public CargaDonacion {
        deposito = Deposito.oHistorico(deposito);
    }

    /** Carga sin depósito indicado: la recibió el depósito histórico (Medrano). */
    public CargaDonacion(UUID donanteId, String descripcionGeneral, List<BienDeclarado> bienes) {
        this(donanteId, descripcionGeneral, bienes, Deposito.HISTORICO);
    }
}
