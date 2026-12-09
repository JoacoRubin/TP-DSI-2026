package ar.utn.donatrack.front.api;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Error devuelto por un servicio (traducido desde su Problem Detail RFC 9457). */
public class ErrorApi extends RuntimeException {

    private final int estado;
    private final Map<String, String> errores;

    public ErrorApi(int estado, String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.estado = estado;
        this.errores = errores == null ? Map.of() : errores;
    }

    public int estado() {
        return estado;
    }

    public Map<String, String> errores() {
        return errores;
    }

    public boolean noAutenticado() {
        return estado == 401;
    }

    /** Nombre del campo, tal como lo ve el usuario, para las claves que devuelven los servicios. */
    private static final Map<String, String> ETIQUETAS = Map.ofEntries(
            Map.entry("razonSocial", "Razón social"), Map.entry("subcategoriaId", "Subcategoría"),
            Map.entry("telefono", "Teléfono"), Map.entry("descripcion", "Descripción"),
            Map.entry("codigoPostal", "Código postal"), Map.entry("numeroDocumento", "Número de documento"),
            Map.entry("tipoDocumento", "Tipo de documento"), Map.entry("cuit", "CUIT"), Map.entry("whatsapp", "WhatsApp"),
            Map.entry("latitud", "Ubicación en el mapa"), Map.entry("longitud", "Ubicación en el mapa"),
            Map.entry("representanteNombre", "Nombre del representante"),
            Map.entry("representanteEmail", "Email del representante"), Map.entry("clave", "Contraseña"),
            Map.entry("confirmacion", "Confirmación de la contraseña"), Map.entry("genero", "Género"),
            Map.entry("medioPreferido", "Medio de aviso preferido"), Map.entry("terminos", "Términos y condiciones"),
            Map.entry("deposito", "Depósito"), Map.entry("categoriaId", "Categoría"));

    /**
     * Errores por nombre de campo del formulario: los servicios validan objetos anidados ("direccion.localidad",
     * "emails[0]") y el formulario del front los tiene planos ("localidad", "emails").
     */
    public Map<String, String> porCampo() {
        Map<String, String> porCampo = new LinkedHashMap<>();
        errores.forEach((clave, msg) -> porCampo.putIfAbsent(campo(clave), msg));
        return porCampo;
    }

    /** Mensaje para mostrar: detalle + errores de campos, con el nombre que ve el usuario. */
    public String mensajeCompleto() {
        if (errores.isEmpty()) {
            return getMessage();
        }
        StringBuilder sb = new StringBuilder(getMessage() == null ? "Revisá los datos" : getMessage()).append(": ");
        porCampo().forEach((campo, msg) -> sb.append(etiqueta(campo)).append(": ").append(minuscula(msg)).append("; "));
        return sb.substring(0, sb.length() - 2);
    }

    static String campo(String clave) {
        String sinIndices = clave.replaceAll("\\[\\d+]", "");
        return sinIndices.substring(sinIndices.lastIndexOf('.') + 1);
    }

    static String etiqueta(String campo) {
        String conocida = ETIQUETAS.get(campo);
        if (conocida != null) {
            return conocida;
        }
        String palabras = campo.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase(Locale.ROOT);
        return Character.toUpperCase(palabras.charAt(0)) + palabras.substring(1);
    }

    private static String minuscula(String msg) {
        return msg == null || msg.isEmpty() ? "" : Character.toLowerCase(msg.charAt(0)) + msg.substring(1);
    }
}
