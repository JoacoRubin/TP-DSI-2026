package ar.utn.donatrack.front.api;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría: los errores de formulario mostraban las claves internas ("razonSocial Es obligatorio") y no marcaban campos. */
class ErrorApiTest {

    private static ErrorApi errorDeValidacion() {
        Map<String, String> errores = new LinkedHashMap<>();
        errores.put("razonSocial", "Es obligatorio");
        errores.put("direccion.localidad", "Es obligatorio");
        errores.put("emails[0]", "Formato de email inválido");
        errores.put("subcategoriaId", "Es obligatorio");
        return new ErrorApi(400, "Revisá los campos marcados", errores);
    }

    @Test
    void elMensajeUsaEtiquetasParaElUsuarioYNoLasClavesInternas() {
        String mensaje = errorDeValidacion().mensajeCompleto();

        assertThat(mensaje).startsWith("Revisá los campos marcados: ")
                .contains("Razón social: es obligatorio")
                .contains("Localidad: es obligatorio")
                .contains("Emails: formato de email inválido")
                .contains("Subcategoría: es obligatorio")
                .doesNotContain("razonSocial").doesNotContain("direccion.").doesNotContain("[0]");
    }

    @Test
    void unaClaveSinEtiquetaConocidaSeLeeComoTexto() {
        ErrorApi e = new ErrorApi(400, "Datos inválidos", Map.of("pesoTotalKg", "Debe ser mayor a cero"));

        assertThat(e.mensajeCompleto()).contains("Peso total kg: debe ser mayor a cero").doesNotContain("pesoTotalKg");
    }

    @Test
    void cadaErrorQuedaAsociadoAlNombreDelCampoDelFormulario() {
        assertThat(errorDeValidacion().porCampo()).containsExactly(
                Map.entry("razonSocial", "Es obligatorio"),
                Map.entry("localidad", "Es obligatorio"),
                Map.entry("emails", "Formato de email inválido"),
                Map.entry("subcategoriaId", "Es obligatorio"));
    }
}
