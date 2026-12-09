package ar.utn.donatrack.soporte.web;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.PropertyCustomizer;

import java.util.Arrays;

/**
 * Ajustes para que el OpenAPI diga lo que la API hace (auditoría M-02):
 * <ul>
 *   <li>Las respuestas sin {@code produces} salían como {@code *&#47;*}; las que devuelven JSON se declaran como tal.
 *       Las binarias (fotos, constancias) no se tocan.</li>
 *   <li>Un texto {@code @NotBlank} con {@code @Size(max)} figuraba con {@code minLength: 0}.</li>
 * </ul>
 */
public class OpenApiExacto implements OpenApiCustomizer, PropertyCustomizer {

    private static final String CUALQUIERA = "*/*";
    /** Marca interna: swagger-core aplica @Size después de los PropertyCustomizer y pisaría el mínimo. */
    private static final String NO_VACIO = "x-donatrack-no-vacio";

    @Override
    public void customise(OpenAPI api) {
        if (api.getComponents() != null && api.getComponents().getSchemas() != null) {
            api.getComponents().getSchemas().values().forEach(OpenApiExacto::aplicarMinimos);
        }
        if (api.getPaths() == null) {
            return;
        }
        api.getPaths().values().forEach(ruta -> ruta.readOperations().forEach(op -> {
            if (op.getResponses() != null) {
                op.getResponses().values().forEach(r -> declararJson(r.getContent()));
            }
        }));
    }

    private static void aplicarMinimos(Schema<?> esquema) {
        if (esquema.getProperties() == null) {
            return;
        }
        esquema.getProperties().values().forEach(propiedad -> {
            if (propiedad.getExtensions() != null && propiedad.getExtensions().remove(NO_VACIO) != null) {
                if (propiedad.getMinLength() == null || propiedad.getMinLength() < 1) {
                    propiedad.setMinLength(1);
                }
                if (propiedad.getExtensions().isEmpty()) {
                    propiedad.setExtensions(null);
                }
            }
        });
    }

    private static void declararJson(Content contenido) {
        if (contenido == null || !contenido.containsKey(CUALQUIERA)) {
            return;
        }
        MediaType medio = contenido.get(CUALQUIERA);
        Schema<?> esquema = medio.getSchema();
        boolean binario = esquema != null && "binary".equals(esquema.getFormat());
        if (!binario) {
            contenido.remove(CUALQUIERA);
            contenido.addMediaType("application/json", medio);
        }
    }

    @Override
    public Schema customize(Schema propiedad, AnnotatedType tipo) {
        boolean noVacio = tipo.getCtxAnnotations() != null && Arrays.stream(tipo.getCtxAnnotations())
                .anyMatch(a -> a instanceof NotBlank || a instanceof NotEmpty);
        // Con OpenAPI 3.1 el tipo viene en getTypes() y getType() queda en null.
        boolean texto = "string".equals(propiedad.getType()) || propiedad.getTypes() != null && propiedad.getTypes().contains("string");
        if (noVacio && texto) {
            propiedad.addExtension(NO_VACIO, true);
        }
        return propiedad;
    }
}
