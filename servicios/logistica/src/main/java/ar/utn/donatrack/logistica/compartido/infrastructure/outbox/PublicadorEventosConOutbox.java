package ar.utn.donatrack.logistica.compartido.infrastructure.outbox;

import ar.utn.donatrack.contratos.Colas;
import ar.utn.donatrack.contratos.eventos.EventosLogistica;
import ar.utn.donatrack.logistica.compartido.application.PublicadorEventos;

/**
 * Los eventos de Logística hacia Donaciones pasan por la bandeja de salida: con el broker caído, el caso de uso
 * termina bien y el evento sale cuando el broker vuelve (antes, la publicación directa daba 500 con el cambio ya
 * guardado y Donaciones nunca se enteraba).
 */
public class PublicadorEventosConOutbox implements PublicadorEventos {

    private final PublicadorColasConOutbox colas;

    public PublicadorEventosConOutbox(PublicadorColasConOutbox colas) {
        this.colas = colas;
    }

    public void publicar(EventosLogistica.EntregaPlanificada e) { colas.publicar(Colas.DONACIONES_DESDE_LOGISTICA, e); }
    public void publicar(EventosLogistica.RutaIniciada e) { colas.publicar(Colas.DONACIONES_DESDE_LOGISTICA, e); }
    public void publicar(EventosLogistica.EntregaRealizada e) { colas.publicar(Colas.DONACIONES_DESDE_LOGISTICA, e); }
    public void publicar(EventosLogistica.EntregaNoSatisfactoria e) { colas.publicar(Colas.DONACIONES_DESDE_LOGISTICA, e); }
    public void publicar(EventosLogistica.EntregaReprogramada e) { colas.publicar(Colas.DONACIONES_DESDE_LOGISTICA, e); }
}
