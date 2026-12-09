package ar.utn.donatrack.contratos.errores;

/** Traducida a HTTP 404 por la capa web. */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String recurso, Object id) {
        super(recurso + " inexistente: " + id); // "inexistente" no tiene género: sirve para Donación, Entrega, Ruta...
    }

    /** Con un mensaje armado para el usuario. */
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
