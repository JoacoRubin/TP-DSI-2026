package ar.utn.donatrack.donaciones;

import ar.utn.donatrack.donaciones.catalogo.domain.CatalogoRepositorio;
import ar.utn.donatrack.donaciones.catalogo.domain.Categoria;
import ar.utn.donatrack.donaciones.catalogo.domain.Subcategoria;
import ar.utn.donatrack.donaciones.compartido.application.Notificador;
import ar.utn.donatrack.donaciones.compartido.application.PublicadorEventos;
import ar.utn.donatrack.donaciones.compartido.application.ServicioCuentas;
import ar.utn.donatrack.donaciones.compartido.application.ServicioLogistica;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test de integración: contexto Spring real + JPA sobre H2 en memoria + seguridad. Sólo se
 * reemplazan los puertos que salen del proceso (otros servicios y el broker).
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability(tracing = false)
@ActiveProfiles("test")
class DonacionesApiIntegracionTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    CatalogoRepositorio catalogo;

    @MockitoBean
    ServicioCuentas cuentas;
    @MockitoBean
    ServicioLogistica logistica;
    @MockitoBean
    Notificador notificador;
    @MockitoBean
    PublicadorEventos eventos;

    private final Subcategoria sillas = new Subcategoria(UUID.randomUUID(), "Sillas");

    private static RequestPostProcessor admin() {
        return jwt().jwt(j -> j.claim("rol", "ADMIN").claim("email", "admin@donatrack.org"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static RequestPostProcessor donante(String id) {
        return jwt().jwt(j -> j.claim("rol", "DONANTE").claim("email", "ana@mail.com").claim("ref", id))
                .authorities(new SimpleGrantedAuthority("ROLE_DONANTE"));
    }

    @BeforeEach
    void preparar() {
        catalogo.guardar(new Categoria(UUID.randomUUID(), "Mobiliario " + UUID.randomUUID(), false, true, List.of(sillas)));
        when(cuentas.crear(any())).thenAnswer(inv -> {
            ServicioCuentas.NuevaCuenta c = inv.getArgument(0);
            return new ServicioCuentas.CuentaCreada(c.email(), true, "token");
        });
    }

    /** DNI distinto por alta: dos donantes no pueden compartir documento (DocumentoUnicoTest). */
    private static final java.util.concurrent.atomic.AtomicInteger DNI = new java.util.concurrent.atomic.AtomicInteger(30_000_000);

    private String registrarDonante(String email) throws Exception {
        String body = """
                {"nombre":"Ana","apellido":"Pérez","edad":34,"tipoDocumento":"DNI","numeroDocumento":"%d",
                 "genero":"FEMENINO","direccion":{"calle":"Medrano","altura":"951","localidad":"CABA"},
                 "contacto":{"email":"%s"}}""".formatted(DNI.incrementAndGet(), email);
        String r = mvc.perform(post("/api/donantes/humanas").with(admin()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(r).get("id").asText();
    }

    @Test
    void saludoPublico() throws Exception {
        mvc.perform(get("/api/saludo"))
                .andExpect(status().isOk())
                .andExpect(content().string("Hola desde el servicio de Donaciones."));
    }

    @Test
    void exponeMetricasParaPrometheusEtiquetadasConElServicio() throws Exception {
        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("application=\"donaciones\"")));
    }

    @Test
    void sinTokenNoSePuedeRegistrarDonaciones() throws Exception {
        mvc.perform(post("/api/donaciones").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                // Auditoría H-10: los 401 y 403 de la cadena de seguridad salían sin cuerpo
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("No autenticado"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().exists("WWW-Authenticate"));
    }

    @Test
    void unDonanteNoPuedeRegistrarDonaciones() throws Exception {
        mvc.perform(post("/api/donaciones").with(donante(UUID.randomUUID().toString()))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Sin permiso"));
    }

    /** Auditoría H-03: un elemento null en una lista daba 500 (NullPointerException en el controlador). */
    @Test
    void unElementoNuloEnUnaListaEsUn400QueDiceCual() throws Exception {
        mvc.perform(post("/api/donaciones").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"donanteId\":\"" + UUID.randomUUID() + "\",\"bienes\":[null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores['bienes[0]']").exists());
        mvc.perform(post("/api/registro/donantes/juridicas").contentType(MediaType.APPLICATION_JSON).content("""
                        {"razonSocial":"QA","tipo":"EMPRESA","rubro":"x","cuit":"30-71234568-0",
                         "contacto":{"email":"qa-nulo@prueba.test"},"representantes":[null],"clave":"Prueba1234!"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores['representantes[0]']").exists());
    }

    /** Auditoría B-13: sin @Valid, una asignación sin necesidad llegaba al caso de uso y daba un 422 confuso. */
    @Test
    void unaAsignacionSinNecesidadEsUn400() throws Exception {
        mvc.perform(post("/api/donaciones/" + UUID.randomUUID() + "/asignacion").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.necesidadId").exists());
    }

    /** Auditoría B-14: pedir un estado que sólo alcanza el flujo es una regla de negocio (422), no un dato inválido. */
    @Test
    void pedirUnEstadoQueSoloAlcanzaElFlujoEsUn422() throws Exception {
        mvc.perform(patch("/api/donaciones/" + UUID.randomUUID() + "/estado").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENTREGADA\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    /** Auditoría B-20: ?pagina=-1 respondía 400 "Page index must not be less than zero" (interno y en inglés). */
    @Test
    void unaPaginaNegativaSeTomaComoLaPrimera() throws Exception {
        mvc.perform(get("/api/donaciones?pagina=-1").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/api/donantes?pagina=-1").with(admin())).andExpect(status().isOk());
    }

    /** Auditoría B-07: una foto que no existe respondía 422 "Imagen inexistente" en vez de 404. */
    @Test
    void unaFotoQueNoExisteEsUn404() throws Exception {
        mvc.perform(get("/api/fotos/no-existe.jpg")).andExpect(status().isNotFound());
    }

    /** Auditoría M-02: el OpenAPI sólo documentaba 200 y 201, sin las respuestas de error ni su esquema. */
    @Test
    void elOpenApiDocumentaLosErroresConProblemDetail() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.schemas.ProblemDetail").exists())
                .andExpect(jsonPath("$.paths['/api/donaciones'].post.responses['400'].content['application/problem+json']").exists())
                .andExpect(jsonPath("$.paths['/api/donaciones'].post.responses['422'].content['application/problem+json'].schema['$ref']")
                        .value("#/components/schemas/ProblemDetail"))
                .andExpect(jsonPath("$.paths['/api/donaciones'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/donaciones'].post.responses['201']").exists());
    }

    /** Auditoría M-02: obligatorios, textos no vacíos y JSON en lugar de "*&#47;*". */
    @Test
    void elOpenApiDiceQueCamposSonObligatoriosYQueResponderaJson() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.schemas.NecesidadRequest.required", org.hamcrest.Matchers.hasItem("cantidad")))
                .andExpect(jsonPath("$.components.schemas.ActualizarNecesidadRequest.required", org.hamcrest.Matchers.hasItem("cantidad")))
                .andExpect(jsonPath("$.components.schemas.NecesidadRequest.properties.descripcion.minLength").value(1))
                .andExpect(jsonPath("$.components.schemas.DireccionDto.properties.latitud.description").exists())
                .andExpect(jsonPath("$.paths['/api/donaciones'].get.responses['200'].content['application/json']").exists())
                .andExpect(jsonPath("$.paths['/api/donaciones'].get.responses['200'].content['*/*']").doesNotExist());
    }

    /** Auditoría H-05: fotos e importaciones son multipart, pero el OpenAPI las publicaba como JSON (y así daban 500). */
    @Test
    void lasSubidasDeArchivosSeDeclaranMultipart() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/fotos'].post.requestBody.content['multipart/form-data']").exists())
                .andExpect(jsonPath("$.paths['/api/importaciones'].post.requestBody.content['multipart/form-data']").exists())
                .andExpect(jsonPath("$.paths['/api/fotos'].post.requestBody.content['application/json']").doesNotExist());
        mvc.perform(post("/api/fotos").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    /** Auditoría H-01: en un endpoint público, un JSON mal formado respondía 401 vacío en vez de 400. */
    @Test
    void unRegistroPublicoConJsonMalFormadoEsUn400() throws Exception {
        mvc.perform(post("/api/registro/donantes/humanas").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void flujoCompleto_registrarCargaSegmentarConsultarYVencer() throws Exception {
        String donanteId = registrarDonante("ana" + UUID.randomUUID() + "@mail.com");

        String carga = """
                {"donanteId":"%s","descripcionGeneral":"Mudanza",
                 "bienes":[{"descripcion":"Silla","subcategoriaId":"%s","cantidad":6,"estadoUso":"USADO"},
                           {"descripcion":"Silla plegable","subcategoriaId":"%s","cantidad":4,"estadoUso":"USADO"}]}"""
                .formatted(donanteId, sillas.id(), sillas.id());
        String r = mvc.perform(post("/api/donaciones").with(admin()).contentType(MediaType.APPLICATION_JSON).content(carga))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cantidadTotal").value(10))
                .andExpect(jsonPath("$[0].estado").value("EN_DEPOSITO"))
                .andReturn().getResponse().getContentAsString();
        String donacionId = json.readTree(r).get(0).get("id").asText();

        // El donante ve su donación (y sólo las suyas, aunque pida otras)
        mvc.perform(get("/api/donaciones").param("donanteId", UUID.randomUUID().toString()).with(donante(donanteId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));

        mvc.perform(patch("/api/donaciones/" + donacionId + "/estado").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"VENCIDA\",\"motivo\":\"Humedad\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("VENCIDA"))
                .andExpect(jsonPath("$.historial.length()").value(2));
    }

    @Test
    void laCargaQuedaEnElDepositoElegidoYUnDepositoInexistenteEsUn400() throws Exception {
        String donanteId = registrarDonante("deposito" + UUID.randomUUID() + "@mail.com");
        String carga = """
                {"donanteId":"%s","deposito":"%s","bienes":[{"descripcion":"Silla","subcategoriaId":"%s","cantidad":3,"estadoUso":"USADO"}]}""";

        mvc.perform(post("/api/donaciones").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(carga.formatted(donanteId, "MOZART", sillas.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].deposito").value("MOZART"))
                .andExpect(jsonPath("$[0].depositoNombre").value("Campus Mozart 2300"));

        mvc.perform(post("/api/donaciones").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(carga.formatted(donanteId, "PACHECO", sillas.id())))
                .andExpect(status().isBadRequest());
    }

    /** Entrega final: los paneles muestran gráficos con las estadísticas de lo que cada actor puede ver. */
    @Test
    void lasEstadisticasDelDonanteSoloCuentanSusDonaciones() throws Exception {
        String donanteId = registrarDonante("estadisticas" + UUID.randomUUID() + "@mail.com");
        String carga = """
                {"donanteId":"%s","bienes":[{"descripcion":"Silla","subcategoriaId":"%s","cantidad":7,"estadoUso":"USADO"}]}"""
                .formatted(donanteId, sillas.id());
        mvc.perform(post("/api/donaciones").with(admin()).contentType(MediaType.APPLICATION_JSON).content(carga))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/donaciones/estadisticas").with(donante(donanteId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.bienes").value(7))
                .andExpect(jsonPath("$.porMes.length()").value(6))
                .andExpect(jsonPath("$.porEstado[0].clave").value("EN_DEPOSITO"))
                .andExpect(jsonPath("$.porEstado[0].etiqueta").value("En depósito"))
                .andExpect(jsonPath("$.porCategoria[0].cantidad").value(1));
        // La administración ve también las de los demás.
        mvc.perform(get("/api/donaciones/estadisticas").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    /** Pruebas exploratorias: en el registro y en las necesidades un texto largo daba un 409 genérico. */
    @Test
    void enElRegistroYLasNecesidadesUnTextoLargoEsUn400ConElCampo() throws Exception {
        String largo = "x".repeat(300);
        String donante = """
                {"nombre":"%s","apellido":"Pérez","edad":34,"tipoDocumento":"DNI","numeroDocumento":"%d","genero":"FEMENINO",
                 "direccion":{"calle":"%s","altura":"951","localidad":"CABA"},"contacto":{"email":"l%s@mail.com","telefono":"%s"},"clave":"Donar2026"}"""
                .formatted(largo, DNI.incrementAndGet(), largo, UUID.randomUUID(), "1".repeat(300));
        assertThat(erroresDe(post("/api/registro/donantes/humanas"), donante))
                .contains("nombre", "direccion.calle", "contacto.telefono");

        String entidad = """
                {"razonSocial":"%s","direccion":{"calle":"Medrano","localidad":"CABA"},"telefono":"1","emails":["e%s@mail.com"]}"""
                .formatted(largo, UUID.randomUUID());
        assertThat(erroresDe(post("/api/entidades").with(admin()), entidad)).contains("razonSocial");

        String necesidad = """
                {"tipo":"EXTRAORDINARIA","subcategoriaId":"%s","descripcion":"%s","cantidad":1}"""
                .formatted(sillas.id(), "n".repeat(1001));
        assertThat(erroresDe(post("/api/entidades/" + UUID.randomUUID() + "/necesidades").with(admin()), necesidad))
                .contains("descripcion");
    }

    private java.util.List<String> erroresDe(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder pedido,
                                             String cuerpo) throws Exception {
        String r = mvc.perform(pedido.contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        java.util.List<String> campos = new java.util.ArrayList<>();
        JsonNode errores = json.readTree(r).get("errores");
        assertThat(errores).as("400 sin errores por campo: %s", r).isNotNull();
        errores.fieldNames().forEachRemaining(campos::add);
        return campos;
    }

    @Test
    void unTextoMasLargoQueSuColumnaEsUn400ConElCampoYNoUn500() throws Exception {
        // Informe de pruebas (problema 5): 5000 caracteres de descripción daban 500 ("Value too long for column").
        String donanteId = registrarDonante("largo" + UUID.randomUUID() + "@mail.com");
        String carga = """
                {"donanteId":"%s","descripcionGeneral":"%s",
                 "bienes":[{"descripcion":"%s","subcategoriaId":"%s","cantidad":1,"estadoUso":"NUEVO"}]}"""
                .formatted(donanteId, "g".repeat(1001), "d".repeat(5000), sillas.id());
        String r = mvc.perform(post("/api/donaciones").with(admin()).contentType(MediaType.APPLICATION_JSON).content(carga))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        JsonNode errores = json.readTree(r).get("errores");
        assertThat(errores.has("bienes[0].descripcion")).isTrue();
        assertThat(errores.has("descripcionGeneral")).isTrue();
    }

    @Test
    void lasReglasDeNegocioSeDevuelvenComo422ConDetalle() throws Exception {
        String donanteId = registrarDonante("beto" + UUID.randomUUID() + "@mail.com");
        String carga = """
                {"donanteId":"%s","bienes":[{"descripcion":"Silla","subcategoriaId":"%s","cantidad":1}]}"""
                .formatted(donanteId, sillas.id());
        String r = mvc.perform(post("/api/donaciones").with(admin()).contentType(MediaType.APPLICATION_JSON).content(carga))
                .andExpect(status().isUnprocessableEntity())
                .andReturn().getResponse().getContentAsString();
        JsonNode problema = json.readTree(r);
        assertThat(problema.get("detail").asText()).contains("nuevo o usado");
    }

    @Test
    void lasValidacionesDeEntradaDevuelven400ConLosCampos() throws Exception {
        mvc.perform(post("/api/donantes/humanas").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists());
    }
}
