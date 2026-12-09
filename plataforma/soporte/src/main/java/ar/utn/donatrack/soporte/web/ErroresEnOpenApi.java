package ar.utn.donatrack.soporte.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Documenta en cada operación las respuestas de error que arma {@link ManejadorErroresApi}, con el esquema
 * Problem Details (RFC 9457). Antes el OpenAPI sólo mostraba los 200/201 y el cliente no sabía qué esperar.
 */
public class ErroresEnOpenApi implements OpenApiCustomizer {

    private static final String ESQUEMA = "ProblemDetail";
    private static final Map<String, String> ERRORES = new LinkedHashMap<>();

    static {
        ERRORES.put("400", "Datos inválidos (formato, campos obligatorios o topes)");
        ERRORES.put("401", "Falta el token o no es válido");
        ERRORES.put("403", "El rol o el dueño no corresponden");
        ERRORES.put("404", "Recurso inexistente");
        ERRORES.put("409", "El dato ya está registrado (email, documento...)");
        ERRORES.put("422", "Regla de negocio violada");
        ERRORES.put("503", "Un servicio del que depende no está disponible");
    }

    @Override
    public void customise(OpenAPI api) {
        api.getComponents().addSchemas(ESQUEMA, new ObjectSchema()
                .addProperty("type", new StringSchema().example("about:blank"))
                .addProperty("title", new StringSchema().example("Regla de negocio violada"))
                .addProperty("status", new IntegerSchema().example(422))
                .addProperty("detail", new StringSchema().example("La donación ya no está disponible para asignar"))
                .addProperty("instance", new StringSchema().example("/api/donaciones/…")));
        if (api.getPaths() == null) {
            return;
        }
        api.getPaths().values().forEach(ruta -> ruta.readOperations().forEach(ErroresEnOpenApi::documentar));
    }

    private static void documentar(Operation op) {
        if (op.getResponses() == null) {
            op.setResponses(new ApiResponses());
        }
        Schema<?> referencia = new Schema<>().$ref("#/components/schemas/" + ESQUEMA);
        ERRORES.forEach((codigo, descripcion) -> op.getResponses().putIfAbsent(codigo, new ApiResponse()
                .description(descripcion)
                .content(new Content().addMediaType("application/problem+json", new MediaType().schema(referencia)))));
    }
}
