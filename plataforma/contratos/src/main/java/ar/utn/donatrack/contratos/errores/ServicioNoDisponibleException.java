package ar.utn.donatrack.contratos.errores;

/** Un servicio del que dependemos no respondió. Traducida a HTTP 503 por la capa web: se puede reintentar. */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }

    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
