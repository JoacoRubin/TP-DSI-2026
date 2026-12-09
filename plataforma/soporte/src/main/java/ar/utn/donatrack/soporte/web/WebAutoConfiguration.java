package ar.utn.donatrack.soporte.web;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.ZoneId;

@AutoConfiguration
@Import(ManejadorErroresApi.class)
public class WebAutoConfiguration {

    /**
     * JSON estricto en la entrada: un enum no se acepta por su número (reordenar el enum cambiaría el valor de los
     * clientes que mandan números) y un decimal no se trunca en silencio en un campo entero.
     */
    @Bean
    public org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer jsonEstricto() {
        return b -> b.featuresToEnable(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                .featuresToDisable(com.fasterxml.jackson.databind.DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }

    /** Reloj inyectable: los casos de uso nunca llaman a now() directo, así se testean. */
    @Bean
    @ConditionalOnMissingBean
    public Clock reloj() {
        return Clock.system(ZoneId.of("America/Argentina/Buenos_Aires"));
    }

    /** Las respuestas de error (Problem Details) en todas las operaciones del OpenAPI. */
    @Bean
    public ErroresEnOpenApi erroresEnOpenApi() {
        return new ErroresEnOpenApi();
    }

    /** Tipos de contenido y largos mínimos exactos en el OpenAPI. */
    @Bean
    public OpenApiExacto openApiExacto() {
        return new OpenApiExacto();
    }

    @Bean
    @ConditionalOnMissingBean
    public OpenAPI openApi(@Value("${spring.application.name:donatrack}") String nombre) {
        return new OpenAPI()
                .info(new Info().title("DonaTrack - " + nombre).version("1.0"))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
