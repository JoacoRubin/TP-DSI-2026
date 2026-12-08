package ar.utn.donatrack.donaciones.compartido.application;

import ar.utn.donatrack.contratos.depositos.Deposito;

import java.util.UUID;

/**
 * Puerto de salida hacia Logística. Los comandos son ASINCRÓNICOS y confiables: se registran en
 * la transacción del caso de uso (outbox) y se entregan después, en orden por donación.
 */
public interface ServicioLogistica {

    /**
     * Pide que la donación asignada se incluya en la próxima planificación de rutas. Lleva datos
     * desnormalizados (nombre de la entidad, dirección, descripción) para que Logística pueda
     * mostrar mapas y comprobantes sin consultar a Donaciones. {@code deposito}: de dónde sale el camión.
     */
    void solicitarEntrega(SolicitudEntrega solicitud);

    void cancelarEntrega(UUID donacionId);

    record SolicitudEntrega(UUID donacionId, UUID donanteId, String donanteNombre, UUID entidadId,
                            String entidadNombre, String direccion, double latitud, double longitud,
                            String descripcion, String subcategoria, int cantidad, String unidad,
                            double pesoKg, double volumenM3, Deposito deposito) {
    }
}
