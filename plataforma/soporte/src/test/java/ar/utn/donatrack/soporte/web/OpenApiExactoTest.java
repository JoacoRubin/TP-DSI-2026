package ar.utn.donatrack.soporte.web;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.BinarySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría M-02: las respuestas salían como "*&#47;*" y un @NotBlank figuraba con minLength 0. */
class OpenApiExactoTest {

    private final OpenApiExacto exacto = new OpenApiExacto();

    record Ejemplo(@NotBlank @Size(max = 10) String nombre, @Size(max = 10) String apodo) {
    }

    private static ApiResponse respuesta(Schema<?> esquema) {
        return new ApiResponse().content(new Content().addMediaType("*/*", new MediaType().schema(esquema)));
    }

    @Test
    void lasRespuestasJsonSeDeclaranComoJsonYLasBinariasNoSeTocan() {
        Operation op = new Operation().responses(new ApiResponses()
                .addApiResponse("200", respuesta(new ObjectSchema()))
                .addApiResponse("201", respuesta(new BinarySchema())));
        OpenAPI api = new OpenAPI().paths(new Paths().addPathItem("/x", new PathItem().get(op)));

        exacto.customise(api);

        assertThat(op.getResponses().get("200").getContent()).containsOnlyKeys("application/json");
        assertThat(op.getResponses().get("201").getContent()).containsOnlyKeys("*/*");
    }

    @Test
    void unTextoObligatorioNoPuedeEstarVacio() throws Exception {
        Annotation[] nombre = Ejemplo.class.getDeclaredField("nombre").getAnnotations();
        Annotation[] apodo = Ejemplo.class.getDeclaredField("apodo").getAnnotations();

        // Como lo arma swagger-core para OpenAPI 3.1: el tipo en getTypes(), getType() en null.
        Schema<?> obligatorio = exacto.customize(new Schema<>().types(java.util.Set.of("string")), new AnnotatedType().ctxAnnotations(nombre));
        Schema<?> opcional = exacto.customize(new StringSchema(), new AnnotatedType().ctxAnnotations(apodo));
        // swagger-core aplica @Size después del PropertyCustomizer: el mínimo se fija al final, sobre el documento.
        obligatorio.setMinLength(0);
        opcional.setMinLength(0);
        OpenAPI api = new OpenAPI().components(new io.swagger.v3.oas.models.Components()
                .addSchemas("Ejemplo", new ObjectSchema().addProperty("nombre", obligatorio).addProperty("apodo", opcional)));
        exacto.customise(api);

        assertThat(obligatorio.getMinLength()).isEqualTo(1);
        assertThat(opcional.getMinLength()).isZero();
        assertThat(obligatorio.getExtensions()).as("la marca interna no se publica").isNull();
    }
}
