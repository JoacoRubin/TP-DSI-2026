package ar.utn.donatrack.front.admin;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.web.Formato;
import ar.utn.donatrack.front.web.TablaCsv;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Reportes descargables de la administración (CSV para abrir con Excel o planillas de cálculo). */
@Controller
@RequestMapping("/admin")
class ExportacionesController {

    private static final int TAMANIO_PAGINA = 100; // el máximo que acepta el servicio de donaciones
    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final Apis apis;
    private final Formato fmt;

    ExportacionesController(Apis apis, Formato fmt) {
        this.apis = apis;
        this.fmt = fmt;
    }

    @GetMapping("/donaciones/exportar")
    ResponseEntity<byte[]> donaciones(@RequestParam(required = false) String estado,
                                      @RequestParam(required = false) String categoria) {
        Map<String, String> entidades = apis.donaciones().lista("/api/entidades?texto={t}", "").stream()
                .collect(Collectors.toMap(e -> String.valueOf(e.get("id")), e -> String.valueOf(e.get("razonSocial")),
                        (a, b) -> a));
        Map<String, String> donantes = new HashMap<>();
        TablaCsv tabla = new TablaCsv(List.of("Donación", "Categoría", "Subcategoría", "Cantidad", "Unidad", "Estado",
                "Depósito", "Donante", "Entidad", "Ingreso", "Entrega"));

        int pagina = 0;
        int totalPaginas;
        do {
            Map<String, Object> resultado = apis.donaciones().get(uri(estado, categoria, pagina));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> elementos = (List<Map<String, Object>>) resultado.getOrDefault("elementos", List.of());
            for (Map<String, Object> d : elementos) {
                Object entidadId = d.get("entidadId");
                tabla.fila(Arrays.asList(d.get("descripcionCorta"), d.get("categoria"), d.get("subcategoria"),
                        d.get("cantidadTotal"), d.get("unidad"), d.get("estadoEtiqueta"), d.get("depositoNombre"),
                        donantes.computeIfAbsent(String.valueOf(d.get("donanteId")), this::nombreDonante),
                        entidadId == null ? null : entidades.get(String.valueOf(entidadId)),
                        fecha(d.get("registradaEn")), fecha(d.get("entregadaEn"))));
            }
            totalPaginas = ((Number) resultado.getOrDefault("totalPaginas", 0)).intValue();
            pagina++;
        } while (pagina < totalPaginas);

        String nombre = "donaciones-" + LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires")) + ".csv";
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .body(tabla.bytes());
    }

    private static String uri(String estado, String categoria, int pagina) {
        return UriComponentsBuilder.fromPath("/api/donaciones")
                .queryParamIfPresent("estado", Optional.ofNullable(estado).filter(s -> !s.isBlank()))
                .queryParamIfPresent("categoria", Optional.ofNullable(categoria).filter(s -> !s.isBlank()))
                .queryParam("pagina", pagina).queryParam("tamanio", TAMANIO_PAGINA).build().toUriString();
    }

    private String nombreDonante(String id) {
        Object nombre = apis.donaciones().get("/api/donantes/{id}", id).get("nombreVisible");
        return nombre == null ? null : nombre.toString();
    }

    private String fecha(Object iso) {
        return iso == null ? null : fmt.fecha(iso);
    }
}
