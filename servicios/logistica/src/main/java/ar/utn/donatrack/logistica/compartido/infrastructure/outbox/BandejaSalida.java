package ar.utn.donatrack.logistica.compartido.infrastructure.outbox;

import java.util.List;

/** Colección outbox: se escribe al publicar un evento y se lee al despachar. */
public interface BandejaSalida {

    void guardar(MensajeSaliente mensaje);

    /** Pendientes en orden de inserción. */
    List<MensajeSaliente> pendientes(int limite);

    /** Cuántos mensajes hay en ese estado (para las métricas). */
    long contar(EstadoMensaje estado);
}
