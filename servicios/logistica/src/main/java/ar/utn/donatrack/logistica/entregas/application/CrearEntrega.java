package ar.utn.donatrack.logistica.entregas.application;

import ar.utn.donatrack.contratos.depositos.Deposito;
import ar.utn.donatrack.logistica.entregas.domain.DetalleDonacion;
import ar.utn.donatrack.logistica.entregas.domain.Destino;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EntregaRepositorio;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;

import java.time.Clock;
import java.util.UUID;

/**
 * Donaciones avisa que una donación fue asignada. Idempotente por donación. {@code deposito} es dónde está la
 * donación; un mensaje anterior a los dos depósitos llega sin él y se toma Medrano.
 */
public class CrearEntrega {

    public record Comando(UUID donacionId, UUID donanteId, String donanteNombre, UUID entidadId, String entidadNombre,
                          String direccion, double latitud, double longitud, String descripcion, String subcategoria,
                          int cantidad, String unidad, double pesoKg, double volumenM3,
                          Deposito deposito) {
    }

    private final EntregaRepositorio entregas;
    private final Clock reloj;

    public CrearEntrega(EntregaRepositorio entregas, Clock reloj) {
        this.entregas = entregas;
        this.reloj = reloj;
    }

    /** {@code creada}: false si ya había una entrega activa para la donación (el aviso repetido es idempotente). */
    public record Resultado(Entrega entrega, boolean creada) {
    }

    public Resultado ejecutar(Comando c) {
        var activa = entregas.buscarPorDonacion(c.donacionId()).filter(e -> e.estado() != EstadoEntrega.CANCELADA);
        if (activa.isPresent()) {
            return new Resultado(activa.get(), false);
        }
        Entrega nueva = Entrega.nueva(UUID.randomUUID(), c.donacionId(), c.donanteId(), c.donanteNombre(), c.entidadId(),
                new Destino(c.entidadNombre(), c.direccion(), c.latitud(), c.longitud()),
                new DetalleDonacion(c.descripcion(), c.subcategoria(), c.cantidad(), c.unidad()),
                c.pesoKg(), c.volumenM3(), c.deposito(), reloj.instant());
        Entrega registrada = entregas.registrarSiNoHayActiva(nueva);
        // Si otro aviso simultáneo ganó la carrera, registrarSiNoHayActiva devuelve la suya.
        return new Resultado(registrada, registrada.id().equals(nueva.id()));
    }
}
