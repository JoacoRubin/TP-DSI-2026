package ar.utn.donatrack.donaciones.compartido.infrastructure.persistencia;

/**
 * Prepara un texto de búsqueda para un {@code LIKE ... escape '\'}: "%" y "_" se buscan como caracteres,
 * no como comodines (antes, buscar "%" devolvía todo).
 */
public final class TextoLiteral {

    private TextoLiteral() {
    }

    /** null o en blanco → null (sin filtro); si no, el texto sin espacios de borde y con los comodines escapados. */
    public static String paraLike(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
