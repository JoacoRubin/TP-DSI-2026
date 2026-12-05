package ar.utn.donatrack.logistica.compartido.infrastructure;

import ar.utn.donatrack.soporte.archivos.FormatoImagen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Entrega final: las fotos de las entregas demo son ilustraciones SVG. Un SVG abierto directamente ejecuta los
 * scripts que contenga, así que el texto se escapa siempre, aunque hoy sólo venga de los datos demo.
 */
class IlustracionDemoTest {

    @TempDir
    Path directorio;

    private String generar(String texto) throws Exception {
        AlmacenFotos fotos = new AlmacenFotos(directorio.toString());
        String url = fotos.guardarSvg("demo.svg", texto, "#2563eb");
        assertThat(url).isEqualTo("/api/fotos/demo.svg");
        return Files.readString(directorio.resolve("demo.svg"), StandardCharsets.UTF_8);
    }

    @Test
    void esUnaEscenaConElRotuloYElColorDeLaEntrega() throws Exception {
        String svg = generar("Frazadas");

        assertThat(svg).startsWith("<svg").contains("Frazadas", "#2563eb", "<title>");
    }

    @Test
    void laEscenaMuestraElArticuloEntregadoYNoSiempreLaMismaCaja() throws Exception {
        assertThat(generar("Frazadas")).contains("data-objeto=\"frazadas\"");
        assertThat(generar("Sillas")).contains("data-objeto=\"sillas\"");
        assertThat(generar("Microondas")).contains("data-objeto=\"caja\"");
    }

    @Test
    void laFotoDeUnaEntregaDemoEsLaFotoRealDelArticulo() throws Exception {
        AlmacenFotos fotos = new AlmacenFotos(directorio.toString());

        assertThat(fotos.guardarFotoDemo("demo-1", "Frazadas", "#0b4a8b")).isEqualTo("/api/fotos/demo-1.jpg");
        assertThat(FormatoImagen.detectar(Files.readAllBytes(fotos.resolver("demo-1.jpg")))).contains(FormatoImagen.JPEG);
    }

    @Test
    void siElArticuloNoTieneFotoRealLaEntregaUsaLaEscenaIlustrada() throws Exception {
        AlmacenFotos fotos = new AlmacenFotos(directorio.toString());

        assertThat(fotos.guardarFotoDemo("demo-2", "Microondas", "#0b4a8b")).isEqualTo("/api/fotos/demo-2.svg");
        assertThat(Files.readString(fotos.resolver("demo-2.svg"), StandardCharsets.UTF_8)).contains("data-objeto=\"caja\"");
    }

    @Test
    void elTextoSeEscapa() throws Exception {
        String svg = generar("Lápices & <script>alert(1)</script>");

        assertThat(svg).contains("Lápices &amp; &lt;script&gt;").doesNotContain("<script>");
    }
}
