package ar.utn.donatrack.contratos.errores;

/**
 * Regla de negocio de unicidad: el dato ya está registrado (email, DNI, CUIT...). Se responde 409. Hereda de
 * {@link ReglaDeNegocioException} para que quien ya atrapaba reglas de negocio (p. ej. los errores por fila de la
 * importación) la siga tratando igual.
 */
public class ConflictoException extends ReglaDeNegocioException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
