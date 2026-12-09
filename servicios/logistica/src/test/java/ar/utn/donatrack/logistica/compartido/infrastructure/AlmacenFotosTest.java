package ar.utn.donatrack.logistica.compartido.infrastructure;

import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Informe de pruebas (problema 2): la entidad confirmaba la recepción con un texto declarado como image/png. */
class AlmacenFotosTest {

    @TempDir
    Path dir;

    private static final byte[] PNG_MINIMO = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};

    @Test
    void rechazaUnTextoQueDiceSerPng() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(dir.toString());
        MockMultipartFile falso = new MockMultipartFile("fotos", "foto.png", "image/png",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> almacen.guardar(List.of(falso))).isInstanceOf(ReglaDeNegocioException.class);
        try (var archivos = Files.list(dir)) {
            assertThat(archivos).isEmpty(); // no queda nada publicado
        }
    }

    @Test
    void laExtensionSaleDelContenidoNoDelTipoDeclarado() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(dir.toString());
        MockMultipartFile png = new MockMultipartFile("fotos", "foto.jpg", "image/jpeg", PNG_MINIMO);

        assertThat(almacen.guardar(List.of(png))).singleElement().asString().endsWith(".png");
    }

    /** Auditoría B-08: subir fotos a una entrega cancelada daba 422, pero las fotos quedaban guardadas huérfanas. */
    @Test
    void siElCasoDeUsoFallaLasFotosRecienGuardadasSeBorran() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(dir.toString());
        MockMultipartFile png = new MockMultipartFile("fotos", "foto.png", "image/png", PNG_MINIMO);

        assertThatThrownBy(() -> almacen.guardarPara(List.of(png), urls -> {
            throw new ReglaDeNegocioException("La entrega fue cancelada");
        })).isInstanceOf(ReglaDeNegocioException.class).hasMessage("La entrega fue cancelada");
        try (var archivos = Files.list(dir)) {
            assertThat(archivos).isEmpty();
        }
    }

    @Test
    void siElCasoDeUsoSaleBienLasFotosQuedan() throws Exception {
        AlmacenFotos almacen = new AlmacenFotos(dir.toString());
        MockMultipartFile png = new MockMultipartFile("fotos", "foto.png", "image/png", PNG_MINIMO);

        List<String> urls = almacen.guardarPara(List.of(png), u -> u);
        assertThat(urls).hasSize(1);
        try (var archivos = Files.list(dir)) {
            assertThat(archivos).hasSize(1);
        }
    }
}
