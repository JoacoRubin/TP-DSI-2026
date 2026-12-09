package ar.utn.donatrack.autenticacion.usuarios.application;

/**
 * Mensaje deliberadamente genérico: no revela si el email existe (evita enumeración de usuarios).
 */
public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException() {
        super("Email o contraseña incorrectos");
    }

    /** Para quien no inicia sesión con email (p. ej. un servicio con clientId y clientSecret). */
    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
