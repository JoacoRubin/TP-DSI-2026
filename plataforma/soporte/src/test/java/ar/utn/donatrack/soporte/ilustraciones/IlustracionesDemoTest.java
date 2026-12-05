package ar.utn.donatrack.soporte.ilustraciones;

import ar.utn.donatrack.contratos.demo.DatosDemo;
import ar.utn.donatrack.soporte.archivos.FormatoImagen;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fotos de los datos demo: cada artículo donado tiene su propio dibujo, para que el detalle de una donación y la
 * galería de entregas muestren lo que de verdad se donó y no siempre la misma caja.
 */
class IlustracionesDemoTest {

    private static Set<String> subcategoriasDeLaDemo() {
        return DatosDemo.HISTORIA.stream().map(DatosDemo.DonacionDemo::subcategoria)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    @Test
    void laClaveDelDibujoSaleDelNombreSinTildesNiEspacios() {
        assertThat(IlustracionesDemo.clave("Lápices y lapiceras")).isEqualTo("lapices-y-lapiceras");
        assertThat(IlustracionesDemo.clave("Pañales")).isEqualTo("panales");
        assertThat(IlustracionesDemo.clave("Puré de tomate")).isEqualTo("pure-de-tomate");
    }

    @Test
    void cadaArticuloDeLaDemoTieneSuPropioDibujo() {
        Set<String> subcategorias = subcategoriasDeLaDemo();

        assertThat(subcategorias).hasSizeGreaterThanOrEqualTo(20)
                .allSatisfy(s -> assertThat(IlustracionesDemo.tieneDibujo(s)).as(s).isTrue());
        Set<String> dibujos = subcategorias.stream().map(IlustracionesDemo::objeto).collect(Collectors.toSet());
        assertThat(dibujos).as("ningún artículo comparte dibujo con otro").hasSameSizeAs(subcategorias);
    }

    @Test
    void cadaArticuloDeLaDemoTieneUnaFotoRealEnJpg() {
        for (String s : subcategoriasDeLaDemo()) {
            byte[] foto = IlustracionesDemo.fotoReal(s).orElseThrow(() -> new AssertionError("sin foto: " + s));
            assertThat(FormatoImagen.detectar(foto)).as(s).contains(FormatoImagen.JPEG);
        }
    }

    @Test
    void unArticuloSinFotoRealNoInventaUna() {
        assertThat(IlustracionesDemo.fotoReal("Microondas")).isEmpty();
        assertThat(IlustracionesDemo.fotoReal(null)).isEmpty();
    }

    @Test
    void unArticuloSinDibujoUsaUnaCajaDeCarton() {
        assertThat(IlustracionesDemo.tieneDibujo("Microondas")).isFalse();
        assertThat(IlustracionesDemo.objeto("Microondas")).contains("data-objeto=\"caja\"");
        assertThat(IlustracionesDemo.objeto(null)).contains("data-objeto=\"caja\"");
    }

    @Test
    void laFotoDelBienEsUnSvgConElDibujoYElTextoEscapado() {
        String svg = IlustracionesDemo.fotoDeBien("Frazadas", "Frazadas <script>alert(1)</script> & más");

        assertThat(svg).startsWith("<svg").contains("<title>", "data-objeto=\"frazadas\"",
                "&lt;script&gt;", "&amp; más");
        assertThat(svg).doesNotContain("<script");
    }

    @Test
    void losDibujosNoTienenScriptsNiRecursosExternos() {
        for (String s : subcategoriasDeLaDemo()) {
            String dibujo = IlustracionesDemo.objeto(s);
            assertThat(dibujo).as(s).doesNotContainIgnoringCase("<script")
                    .doesNotContain("href=", "url(http").doesNotContainPattern("\\son[a-z]+=");
        }
    }
}
