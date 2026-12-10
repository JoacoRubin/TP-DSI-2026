package ar.utn.donatrack.front.web;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Toda la app con la estética de la portada: el mismo fondo de colores detrás de cada página y ninguna
 * pantalla con la banda azul oscura del diseño anterior. El texto que va directo sobre el fondo se tiene
 * que seguir leyendo (WCAG 1.4.3, 4.5:1) aun en el punto más intenso de cada mancha.
 */
class EsteticaComunTest {

    static final Path PLANTILLAS = Path.of("src/main/resources/templates");
    static final Path CSS = Path.of("src/main/resources/static/css/donatrack.css");
    static final Path CSS_PORTADA = Path.of("src/main/resources/static/css/portada.css");

    static String css;

    @BeforeAll
    static void leer() throws IOException {
        css = Files.readString(CSS, StandardCharsets.UTF_8);
    }

    @Test
    void elLayoutComunPoneElFondoDeLaPortadaDetrasDeCadaPagina() throws IOException {
        Document layout = Jsoup.parse(Files.readString(PLANTILLAS.resolve("fragmentos/layout.html"), StandardCharsets.UTF_8), "", Parser.htmlParser());

        Element aurora = layout.selectFirst("body > .aurora");
        assertThat(aurora).as("el fondo de colores va en el layout, para todas las páginas").isNotNull();
        assertThat(aurora.attr("aria-hidden")).as("es decorativo: los lectores de pantalla lo ignoran").isEqualTo("true");
        assertThat(aurora.select("span")).hasSize(4);
        assertThat(layout.selectFirst("body > .grano[aria-hidden=true]")).isNotNull();
    }

    @Test
    void ningunaPaginaRepiteElFondoPorSuCuenta() throws IOException {
        try (Stream<Path> archivos = Files.walk(PLANTILLAS)) {
            List<String> conFondoPropio = archivos.filter(p -> p.toString().endsWith(".html"))
                    .filter(p -> !p.endsWith(Path.of("fragmentos/layout.html")))
                    .filter(p -> leerPlantilla(p).contains("class=\"aurora\""))
                    .map(p -> PLANTILLAS.relativize(p).toString()).toList();
            assertThat(conFondoPropio).as("con dos fondos, las manchas se duplican").isEmpty();
        }
    }

    @Test
    void elFondoSeDefineEnLaHojaComunYSeQuietaSiSePideMenosMovimiento() throws IOException {
        assertThat(css).contains(".aurora span {").contains(".grano {");
        // La regla global apaga toda animación (también la de las manchas) si la persona pidió menos movimiento.
        assertThat(bloque(css, "@media (prefers-reduced-motion: reduce)")).contains("*, *::before, *::after").contains("animation: none !important");
        assertThat(Files.readString(CSS_PORTADA, StandardCharsets.UTF_8)).doesNotContain(".aurora");
    }

    @ParameterizedTest
    @ValueSource(strings = {".encabezado-mio {", ".acceso-arte {"})
    void ningunaPantallaConservaLaBandaAzulDelDisenoAnterior(String selector) {
        assertThat(bloque(css, selector)).as(selector).doesNotContain("--c-primario-oscuro");
    }

    @ParameterizedTest
    @ValueSource(strings = {"--c-texto", "--c-texto-suave", "--c-primario"})
    void elTextoSobreElFondoSeLeeAunEnLoMasIntensoDeCadaMancha(String token) {
        String fondo = token("--c-fondo");
        double opacidad = Double.parseDouble(propiedad(bloque(css, ".aurora span {"), "opacity"));
        for (int i = 1; i <= 4; i++) {
            String mancha = propiedad(bloque(css, ".aurora .a" + i + " {"), "background");
            String mezcla = mezclar(mancha, fondo, opacidad);
            assertThat(contraste(token(token), mezcla))
                    .as("%s sobre la mancha %d (%s)", token, i, mezcla)
                    .isGreaterThanOrEqualTo(4.5);
        }
    }

    // ------------------------------------------------------------------ utilidades

    static String leerPlantilla(Path p) {
        try {
            return Files.readString(p, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** El contenido entre la llave que abre {@code inicio} y la que le corresponde. */
    static String bloque(String texto, String inicio) {
        int desde = texto.indexOf(inicio);
        assertThat(desde).as("no está la regla " + inicio).isGreaterThanOrEqualTo(0);
        int llave = texto.indexOf('{', desde);
        int nivel = 0;
        for (int i = llave; i < texto.length(); i++) {
            if (texto.charAt(i) == '{') nivel++;
            if (texto.charAt(i) == '}' && --nivel == 0) return texto.substring(llave + 1, i);
        }
        throw new AssertionError("regla sin cerrar: " + inicio);
    }

    static String propiedad(String reglas, String nombre) {
        Matcher m = Pattern.compile("(?<![-\\w])" + Pattern.quote(nombre) + "\\s*:\\s*([^;]+);").matcher(reglas);
        assertThat(m.find()).as("falta " + nombre).isTrue();
        return m.group(1).trim();
    }

    static String token(String nombre) {
        return propiedad(bloque(css, ":root {"), nombre);
    }

    static String mezclar(String color, String fondo, double opacidad) {
        int[] a = rgb(color), b = rgb(fondo);
        StringBuilder s = new StringBuilder("#");
        for (int i = 0; i < 3; i++) s.append(String.format("%02x", Math.round(opacidad * a[i] + (1 - opacidad) * b[i])));
        return s.toString();
    }

    static int[] rgb(String hex) {
        String h = hex.replace("#", "");
        return new int[]{Integer.parseInt(h.substring(0, 2), 16), Integer.parseInt(h.substring(2, 4), 16), Integer.parseInt(h.substring(4, 6), 16)};
    }

    static double luminancia(String hex) {
        double[] c = new double[3];
        int[] v = rgb(hex);
        for (int i = 0; i < 3; i++) {
            double x = v[i] / 255.0;
            c[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    static double contraste(String a, String b) {
        double la = luminancia(a), lb = luminancia(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }
}
