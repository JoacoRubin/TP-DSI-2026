package ar.utn.donatrack.soporte.web;

import ar.utn.donatrack.contratos.depositos.Deposito;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Auditoría (H-01 y H-10): los errores del framework (JSON mal formado, enum inválido, 415, 405, 500) salían
 * con el formato por defecto de Spring Boot, sin decir qué falló, y en los endpoints públicos terminaban en un
 * 401 vacío. Todo error es un Problem Details en castellano, sin detalles internos.
 */
class ErroresUniformesTest {

    record Pedido(@NotNull String nombre, Deposito deposito, Integer cantidad) {
    }

    /** Valida en el constructor, como PesosSemanticos: Jackson envuelve la excepción al deserializar. */
    record Porcentaje(double valor) {
        Porcentaje {
            if (valor > 1) {
                throw new ar.utn.donatrack.contratos.errores.ReglaDeNegocioException("El porcentaje no puede superar 100%");
            }
        }
    }

    @RestController
    static class ControladorDePrueba {
        @PostMapping("/pedidos")
        String crear(@Valid @RequestBody Pedido p) {
            return p.nombre();
        }

        @PostMapping("/porcentajes")
        double porcentaje(@RequestBody Porcentaje p) {
            return p.valor();
        }

        @PostMapping("/lotes")
        int lote(@RequestBody List<@Valid @NotNull Pedido> pedidos) {
            return pedidos.size();
        }

        @PostMapping(value = "/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        String foto(@RequestPart("archivo") MultipartFile archivo) {
            return archivo.getOriginalFilename();
        }

        @GetMapping("/sin-servicio")
        String sinServicio() {
            throw new ar.utn.donatrack.contratos.errores.ServicioNoDisponibleException("El planificador de rutas no respondió");
        }

        @GetMapping("/duplicado")
        String duplicado() {
            throw new ar.utn.donatrack.contratos.errores.ConflictoException("Ya existe una persona donante con ese documento");
        }

        @GetMapping("/roto")
        String roto() {
            throw new IllegalStateException("NullPointer en RepositorioSecreto línea 42");
        }

        @GetMapping("/prohibido")
        String prohibido() {
            throw new AccessDeniedException("sin rol");
        }
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
            .setControllerAdvice(new ManejadorErroresApi()).build();

    @Test
    void unJsonMalFormadoEsUn400ProblemDetail() throws Exception {
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Pedido inválido"))
                .andExpect(jsonPath("$.detail", containsString("JSON")));
    }

    @Test
    void unValorQueNoEsDelTipoDiceQueCampoFallo() throws Exception {
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"x\",\"deposito\":\"PALERMO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("deposito")))
                .andExpect(jsonPath("$.errores.deposito").exists());
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"x\",\"cantidad\":\"diez\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.cantidad").exists());
    }

    /** Auditoría H-11: la regla quedaba envuelta por Jackson y salía un 400 genérico sin su mensaje. */
    @Test
    void unaReglaDeNegocioAlArmarElCuerpoSigueSiendoUn422ConSuMensaje() throws Exception {
        mvc.perform(post("/porcentajes").contentType(MediaType.APPLICATION_JSON).content("{\"valor\":2}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("El porcentaje no puede superar 100%"));
    }

    @Test
    void unaListaConElementosInvalidosDiceCualFallo() throws Exception {
        mvc.perform(post("/lotes").contentType(MediaType.APPLICATION_JSON).content("[{\"nombre\":\"a\"}, null]"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errores").exists());
    }

    @Test
    void tipoDeContenidoYMetodoEquivocadosSonProblemDetail() throws Exception {
        mvc.perform(post("/fotos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.title").value("Tipo de contenido no soportado"));
        mvc.perform(delete("/pedidos"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.title").value("Método no permitido"));
    }

    @Test
    void unaParteMultipartFaltanteEsUn400() throws Exception {
        mvc.perform(multipart("/fotos").file(new MockMultipartFile("otra", new byte[]{1})))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("archivo")));
    }

    @Test
    void unErrorInesperadoEsUn500SinDetallesInternos() throws Exception {
        mvc.perform(get("/roto"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(not(containsString("RepositorioSecreto"))));
    }

    @Test
    void losErroresDeSeguridadLosSigueResolviendoSpringSecurity() {
        assertThatThrownBy(() -> mvc.perform(get("/prohibido"))).hasRootCauseInstanceOf(AccessDeniedException.class);
    }

    /** Auditoría M-04: un DNI, CUIT o email repetido respondía 422; la convención reserva 409 para la unicidad. */
    @Test
    void unDatoQueYaEstaRegistradoEsUn409ConSuMensaje() throws Exception {
        mvc.perform(get("/duplicado"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ya existe una persona donante con ese documento"));
    }

    /** Auditoría H9: con el planificador caído, planificar respondía 500 "error inesperado". */
    @Test
    void unServicioExternoCaidoEsUn503ConSuMensaje() throws Exception {
        mvc.perform(get("/sin-servicio"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Servicio no disponible"))
                .andExpect(jsonPath("$.detail").value("El planificador de rutas no respondió"));
    }
}
