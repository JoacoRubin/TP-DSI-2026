package ar.utn.donatrack.donaciones.compartido.infrastructure;

import ar.utn.donatrack.soporte.archivos.FormatoImagen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Los bienes de los datos demo llegan con su foto: una foto real del artículo o, si no hay, su ilustración. */
class FotoDemoDeBienTest {

    @TempDir
    Path directorio;

    @Test
    void usaLaFotoRealDelArticuloYSeSirveComoCualquierFoto() throws Exception {
        AlmacenFotos fotos = new AlmacenFotos(directorio.toString());

        String url = fotos.guardarFotoDemo("demo-bien-1", "Mochilas", "Mochilas escolares");

        assertThat(url).isEqualTo("/api/fotos/demo-bien-1.jpg");
        assertThat(FormatoImagen.detectar(Files.readAllBytes(fotos.resolver("demo-bien-1.jpg"))))
                .contains(FormatoImagen.JPEG);
    }

    @Test
    void siElArticuloNoTieneFotoRealUsaSuIlustracion() throws Exception {
        AlmacenFotos fotos = new AlmacenFotos(directorio.toString());

        String url = fotos.guardarFotoDemo("demo-bien-2", "Microondas", "Microondas usado");

        assertThat(url).isEqualTo("/api/fotos/demo-bien-2.svg");
        assertThat(Files.readString(fotos.resolver("demo-bien-2.svg"), StandardCharsets.UTF_8))
                .startsWith("<svg").contains("data-objeto=\"caja\"", "<title>Microondas usado</title>");
    }
}
