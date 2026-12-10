package ar.utn.donatrack.donaciones.importacion.domain;

import ar.utn.donatrack.contratos.demo.DatosDemo;
import ar.utn.donatrack.donaciones.donantes.domain.Documento;
import ar.utn.donatrack.donaciones.donantes.domain.TipoDonante;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * El CSV de la demo ({@code docs/datos/donantes-demo.csv}) pasa por el mismo parser y la misma validación
 * de documento que la importación real, y no choca con los donantes sembrados: importado en vivo, crea
 * todas sus filas sin un solo error.
 */
class DonantesDemoCsvTest {

    private static final Path CSV = Path.of("../../docs/datos/donantes-demo.csv");

    private List<FilaDonante> filas() throws Exception {
        List<String> lineas = Files.readAllLines(CSV, StandardCharsets.UTF_8);
        FormatoCsvDonantes formato = FormatoCsvDonantes.desdeEncabezado(lineas.get(0));
        List<FilaDonante> filas = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            if (!lineas.get(i).isBlank()) {
                filas.add(formato.parsear(lineas.get(i), i + 1));
            }
        }
        return filas;
    }

    @Test
    void todasLasFilasSonValidasParaElImportador() throws Exception {
        List<FilaDonante> filas = filas();
        assertThat(filas).hasSizeBetween(12, 25);
        for (FilaDonante f : filas) {
            assertThatCode(() -> Documento.ingresado(f.tipoDocumento(), f.documento()))
                    .as("línea %d", f.numeroLinea()).doesNotThrowAnyException();
            assertThat(f.email()).as("línea %d", f.numeroLinea()).matches("[^@\\s]+@[^@\\s]+\\.[a-z]+");
        }
    }

    @Test
    void mezclaPersonasHumanasYJuridicas() throws Exception {
        Set<TipoDonante> tipos = filas().stream().map(FilaDonante::tipo).collect(Collectors.toSet());
        assertThat(tipos).containsExactlyInAnyOrder(TipoDonante.HUMANA, TipoDonante.JURIDICA);
    }

    @Test
    void documentosYEmailsSonUnicosYNoChocanConLosDonantesSembrados() throws Exception {
        List<FilaDonante> filas = filas();
        Set<String> sembradosDoc = DatosDemo.DONANTES.stream().map(d -> d.documento().replaceAll("\\D", ""))
                .collect(Collectors.toSet());
        Set<String> sembradosEmail = DatosDemo.DONANTES.stream().map(d -> d.email().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<String> docs = filas.stream().map(f -> f.documento().replaceAll("\\D", "")).toList();
        List<String> emails = filas.stream().map(f -> f.email().toLowerCase(Locale.ROOT)).toList();
        assertThat(docs).doesNotHaveDuplicates().doesNotContainAnyElementsOf(sembradosDoc);
        assertThat(emails).doesNotHaveDuplicates().doesNotContainAnyElementsOf(sembradosEmail);
    }
}
