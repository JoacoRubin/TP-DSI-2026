package ar.utn.donatrack.front.web;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Entrega 4, "Consideraciones para el maquetado": WCAG 2.1 AA, hit área de 48×48, foco visible,
 * layout adaptable y tokens de diseño. Revisa las 50 plantillas Thymeleaf y la hoja de estilos.
 * <p>
 * Cubre lo que se puede verificar sin un navegador: estructura semántica, nombres accesibles de
 * campos, botones, enlaces e imágenes, contraste de los tokens de color y reglas de CSS. No reemplaza
 * una prueba con lector de pantalla ni una auditoría manual (orden de foco, textos que se entiendan).
 * Cada falla lista la plantilla y el elemento, para que sea fácil de corregir.
 */
class AccesibilidadTest {

    static final Path PLANTILLAS = Path.of("src/main/resources/templates");
    static final Path CSS = Path.of("src/main/resources/static/css/donatrack.css");

    /** Plantilla → documento, leídas una sola vez. */
    static final Map<String, Document> DOCUMENTOS = new LinkedHashMap<>();
    static String css;

    @BeforeAll
    static void leer() throws IOException {
        try (Stream<Path> archivos = Files.walk(PLANTILLAS)) {
            archivos.filter(p -> p.toString().endsWith(".html")).sorted().forEach(p -> {
                try {
                    String nombre = PLANTILLAS.relativize(p).toString().replace('\\', '/');
                    // Parser HTML (no XML): igual que el navegador, tolera las etiquetas th:block.
                    DOCUMENTOS.put(nombre, Jsoup.parse(Files.readString(p, StandardCharsets.UTF_8), "", Parser.htmlParser()));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
        css = Files.readString(CSS, StandardCharsets.UTF_8);
    }

    static boolean esPagina(String plantilla) {
        return !plantilla.startsWith("fragmentos/");
    }

    // ================================================================== estructura (WCAG 1.3.1, 2.4.1, 3.1.1)

    @Test
    void seLeyeronTodasLasPlantillas() {
        assertThat(DOCUMENTOS).hasSizeGreaterThanOrEqualTo(50);
    }

    @Test
    void elLayoutDeclaraIdiomaViewportYEnlaceParaSaltarAlContenido() {
        Document layout = DOCUMENTOS.get("fragmentos/layout.html");

        assertThat(layout.selectFirst("html").attr("lang")).as("3.1.1 idioma de la página").startsWith("es");
        assertThat(layout.selectFirst("meta[name=viewport]")).as("layout adaptable en móviles").isNotNull();
        assertThat(layout.selectFirst("meta[name=viewport]").attr("content"))
                .as("1.4.4: no bloquear el zoom").doesNotContain("user-scalable=no").doesNotContain("maximum-scale=1");
        Element saltar = layout.selectFirst("body > a");
        assertThat(saltar).as("2.4.1: el primer elemento del body es el enlace para saltar bloques").isNotNull();
        assertThat(saltar.attr("href")).isEqualTo("#contenido");
        assertThat(layout.selectFirst("nav[aria-label]")).as("la navegación principal tiene nombre").isNotNull();
    }

    @Test
    void cadaPaginaTieneUnUnicoMainDestinoDelEnlaceParaSaltar() {
        List<String> problemas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> {
            if (!esPagina(plantilla)) {
                return;
            }
            var mains = doc.select("main");
            if (mains.size() != 1 || !mains.first().id().equals("contenido")) {
                problemas.add(plantilla + ": tiene " + mains.size() + " <main> (se espera uno con id=\"contenido\")");
            }
        });
        assertThat(problemas).isEmpty();
    }

    @Test
    void cadaPaginaTieneUnTituloPrincipalH1() {
        List<String> problemas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> {
            if (esPagina(plantilla) && doc.select("main h1, main [th\\:replace*=encabezado], main [th\\:insert*=encabezado]").isEmpty()) {
                problemas.add(plantilla + ": no tiene <h1> en el contenido principal");
            }
        });
        assertThat(problemas).as("2.4.6 / 1.3.1: encabezado principal").isEmpty();
    }

    // ================================================================== nombres accesibles (WCAG 1.1.1, 4.1.2)

    @Test
    void todasLasImagenesTienenTextoAlternativo() {
        List<String> problemas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> {
            for (Element img : doc.select("img")) {
                if (!img.hasAttr("alt") && !img.hasAttr("th:alt") && !img.attr("th:attr").contains("alt=")) {
                    problemas.add(plantilla + ": " + resumen(img));
                }
            }
            for (Element svg : doc.select("svg")) {
                boolean decorativo = "true".equals(svg.attr("aria-hidden"));
                boolean conNombre = svg.hasAttr("aria-label") || svg.hasAttr("th:aria-label")
                        || svg.hasAttr("aria-labelledby") || svg.selectFirst("title") != null;
                boolean dentroDeAlgoConNombre = svg.parents().stream().anyMatch(p -> p.hasAttr("aria-label")
                        || p.hasAttr("th:aria-label") || "true".equals(p.attr("aria-hidden")));
                if (!decorativo && !conNombre && !dentroDeAlgoConNombre) {
                    problemas.add(plantilla + ": <svg> sin aria-hidden ni nombre accesible " + resumen(svg));
                }
            }
        });
        assertThat(problemas).as("1.1.1: imágenes con alt (o alt=\"\" si son decorativas)").isEmpty();
    }

    static final Set<String> TIPOS_SIN_ETIQUETA = Set.of("hidden", "submit", "button", "reset", "image");

    @Test
    void todosLosCamposDeFormularioTienenEtiqueta() {
        List<String> problemas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> {
            for (Element campo : doc.select("input, select, textarea")) {
                if (campo.tagName().equals("input") && TIPOS_SIN_ETIQUETA.contains(campo.attr("type").toLowerCase())) {
                    continue;
                }
                if (campo.hasAttr("th:fragment")) {
                    continue; // fragmento con id por parámetro: se controla donde se lo usa (th:replace)
                }
                if (!tieneEtiqueta(campo, doc)) {
                    problemas.add(plantilla + ": " + resumen(campo));
                }
            }
        });
        assertThat(problemas).as("1.3.1 / 3.3.2 / 4.1.2: cada campo con <label> o aria-label").isEmpty();
    }

    static boolean tieneEtiqueta(Element campo, Document doc) {
        for (String a : List.of("aria-label", "th:aria-label", "aria-labelledby", "title", "th:title")) {
            if (!campo.attr(a).isBlank()) {
                return true;
            }
        }
        if (campo.attr("th:attr").contains("aria-label")) {
            return true;
        }
        if (campo.parents().stream().anyMatch(p -> p.tagName().equals("label"))) {
            return true; // <label>Texto <input></label>
        }
        // Uso de un fragmento: th:replace="~{fragmentos/x :: selector('subcategoria', ...)}" → el primer
        // argumento literal es el id que recibe el campo; tiene que haber un <label for> con ese id.
        Matcher fragmento = Pattern.compile("::\\s*\\w+\\(\\s*'([^']+)'").matcher(campo.attr("th:replace") + campo.attr("th:insert"));
        if (fragmento.find() && !doc.select("label[for=" + fragmento.group(1) + "]").isEmpty()) {
            return true;
        }
        // Filas que se agregan con JavaScript desde un <template>: al clonar, el script asigna
        // id = "bien-N-<campo>" y label.htmlFor al mismo valor (admin/donacion-nueva.html).
        String dinamico = campo.attr("data-campo");
        if (!dinamico.isBlank() && campo.parents().stream().anyMatch(p -> p.tagName().equals("template"))
                && !doc.select("template label[data-para=" + dinamico + "]").isEmpty()) {
            return true;
        }
        // <label for="x"> ... <input id="x">, también con expresiones Thymeleaf (th:for="${id}" / th:id="${id}")
        String id = campo.id();
        String thId = campo.attr("th:id");
        for (Element label : doc.select("label")) {
            if ((!id.isBlank() && id.equals(label.attr("for")))
                    || (!thId.isBlank() && thId.equals(label.attr("th:for")))) {
                return true;
            }
        }
        return false;
    }

    @Test
    void botonesYEnlacesTienenUnNombreQueSePuedaLeer() {
        List<String> problemas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> {
            for (Element e : doc.select("button, a[href], a[th:href]")) {
                if (!tieneNombre(e)) {
                    problemas.add(plantilla + ": " + resumen(e));
                }
            }
        });
        assertThat(problemas).as("2.4.4 / 4.1.2: un botón o enlace sólo con ícono necesita aria-label").isEmpty();
    }

    static boolean tieneNombre(Element e) {
        for (String a : List.of("aria-label", "th:aria-label", "aria-labelledby", "title", "th:title")) {
            if (!e.attr(a).isBlank()) {
                return true;
            }
        }
        if (e.attr("th:attr").contains("aria-label")) {
            return true;
        }
        // Texto generado por Thymeleaf (en el elemento o en un hijo visible)
        if (e.hasAttr("th:text") || e.hasAttr("th:utext")) {
            return true;
        }
        Element copia = e.clone();
        copia.select("[aria-hidden=true]").remove();
        if (!copia.select("[th:text], [th:utext], [th:replace], [th:insert]").isEmpty()) {
            return true;
        }
        if (!copia.select("img[alt]").stream().filter(i -> !i.attr("alt").isBlank()).toList().isEmpty()) {
            return true;
        }
        return !copia.text().replaceAll("\\[\\[.*?]]", "x").isBlank();
    }

    /**
     * Auditoría (crítico): la ubicación de la entidad es obligatoria y sólo se marcaba con un clic en el mapa,
     * así que con teclado no había forma de registrarse (WCAG 2.1.1). Ahora se marca el centro del mapa, que
     * se mueve con las flechas, con un botón o con Enter sobre el mapa.
     */
    @Test
    void laUbicacionEnElMapaSePuedeMarcarConTeclado() throws IOException {
        Element mapa = DOCUMENTOS.get("fragmentos/campos.html").getElementById("selector");
        Element boton = DOCUMENTOS.get("fragmentos/campos.html").selectFirst("button[type=button][data-ubicar-centro=selector]");
        String js = Files.readString(Path.of("src/main/resources/static/js/donatrack.js"), StandardCharsets.UTF_8);

        assertThat(boton).as("un botón para marcar el centro del mapa, alcanzable con Tab").isNotNull();
        assertThat(mapa.attr("aria-describedby")).as("la ayuda del mapa explica cómo hacerlo con teclado")
                .contains("ubicacion-teclado");
        assertThat(DOCUMENTOS.get("fragmentos/campos.html").getElementById("ubicacion-teclado")).isNotNull();
        assertThat(js).as("el script conecta el botón y Enter sobre el mapa").contains("data-ubicar-centro")
                .contains("getCenter()").contains("'keydown'");
    }

    /**
     * Auditoría: un formulario rechazado no marcaba ningún campo (0 aria-invalid) y el foco quedaba en el body
     * (WCAG 3.3.1, 3.3.3 y 4.1.3). El layout deja los errores por campo y el script los marca.
     */
    @Test
    void losErroresDeUnFormularioSeMarcanEnCadaCampo() throws IOException {
        Element datos = DOCUMENTOS.get("fragmentos/layout.html").getElementById("errores-campos");
        String js = Files.readString(Path.of("src/main/resources/static/js/donatrack.js"), StandardCharsets.UTF_8);

        assertThat(datos).as("el layout publica los errores por campo que mandó el servicio").isNotNull();
        assertThat(datos.selectFirst("[th:each][th:data-campo]")).isNotNull();
        assertThat(js).as("cada campo con error queda marcado, con su mensaje asociado y el foco en el primero")
                .contains("aria-invalid").contains("aria-describedby").contains("errores-campos").contains(".focus(");
        assertThat(css).containsPattern("\\[aria-invalid=\"?true\"?]");
    }

    /** Auditoría: el "Volver" de las páginas de error era un href="javascript:", que la CSP (sin unsafe-inline) bloquea. */
    @Test
    void ningunEnlaceEjecutaJavaScriptDesdeElHref() {
        List<String> problemas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> doc.select("a[href^=javascript:], a[th:href^=javascript:], [onclick]")
                .forEach(e -> problemas.add(plantilla + ": " + resumen(e))));
        assertThat(problemas).as("la CSP bloquea JavaScript en línea: usar data-* y un listener en donatrack.js").isEmpty();
    }

    // ================================================================== contraste (WCAG 1.4.3 y 1.4.11)

    /** Pares texto/fondo que usa la interfaz, con el mínimo de WCAG AA para texto normal (4.5:1). */
    static final List<String[]> PARES_DE_TEXTO = List.of(
            new String[]{"--c-texto", "--c-superficie"},
            new String[]{"--c-texto", "--c-fondo"},
            new String[]{"--c-texto-suave", "--c-superficie"},
            new String[]{"--c-texto-suave", "--c-fondo"},
            new String[]{"--c-primario", "--c-superficie"},
            new String[]{"--c-primario", "--c-fondo"},
            new String[]{"--c-primario", "--c-primario-suave"},
            new String[]{"--c-superficie", "--c-primario"},        // texto blanco en botones primarios
            new String[]{"--c-superficie", "--c-primario-oscuro"},
            new String[]{"--c-sobre-oscuro", "--c-primario-oscuro"},
            new String[]{"--c-acento-texto", "--c-acento"},       // el amarillo siempre con texto grafito
            new String[]{"--c-exito", "--c-exito-suave"},
            new String[]{"--c-error", "--c-error-suave"},
            new String[]{"--c-aviso", "--c-aviso-suave"},
            new String[]{"--c-info", "--c-info-suave"},
            new String[]{"--c-exito", "--c-superficie"},
            new String[]{"--c-error", "--c-superficie"},
            new String[]{"--c-aviso", "--c-superficie"},
            new String[]{"--c-info", "--c-superficie"});

    @Test
    void losParesDeColorDeTextoCumplenContrasteAA() {
        Map<String, String> tokens = tokensDeColor();
        List<String> problemas = new ArrayList<>();
        for (String[] par : PARES_DE_TEXTO) {
            double r = contraste(tokens.get(par[0]), tokens.get(par[1]));
            if (r < 4.5) {
                problemas.add("%s (%s) sobre %s (%s): %.2f:1".formatted(par[0], tokens.get(par[0]), par[1], tokens.get(par[1]), r));
            }
        }
        assertThat(problemas).as("1.4.3: texto normal con contraste mínimo de 4.5:1").isEmpty();
    }

    @Test
    void losBordesYElFocoSeDistinguenDelFondo() {
        Map<String, String> tokens = tokensDeColor();
        // Hallazgo de este test: el borde era #9ca3af (2.5:1) aunque el CSS decía "3:1".
        assertThat(contraste(tokens.get("--c-borde"), tokens.get("--c-superficie")))
                .as("1.4.11: bordes de campos contra blanco (3:1)").isGreaterThanOrEqualTo(3.0);
        assertThat(contraste(tokens.get("--c-borde"), tokens.get("--c-fondo")))
                .as("1.4.11: bordes de campos contra el fondo gris (3:1)").isGreaterThanOrEqualTo(3.0);
        assertThat(contraste(tokens.get("--c-foco"), tokens.get("--c-superficie")))
                .as("2.4.7 / 1.4.11: el anillo de foco contra el fondo (3:1)").isGreaterThanOrEqualTo(3.0);
    }

    @Test
    void laFormulaDeContrasteEsLaDeWcag() {
        assertThat(contraste("#000000", "#ffffff")).isCloseTo(21.0, org.assertj.core.data.Offset.offset(0.01));
        assertThat(contraste("#777777", "#ffffff")).isCloseTo(4.48, org.assertj.core.data.Offset.offset(0.01));
    }

    static Map<String, String> tokensDeColor() {
        Matcher raiz = Pattern.compile(":root\\s*\\{(.*?)}", Pattern.DOTALL).matcher(css);
        assertThat(raiz.find()).as(":root con los tokens de diseño").isTrue();
        Map<String, String> tokens = new LinkedHashMap<>();
        Matcher m = Pattern.compile("(--c-[a-z-]+)\\s*:\\s*(#[0-9a-fA-F]{6})").matcher(raiz.group(1));
        while (m.find()) {
            tokens.put(m.group(1), m.group(2));
        }
        return tokens;
    }

    /** Razón de contraste de WCAG 2.x entre dos colores #rrggbb. */
    static double contraste(String a, String b) {
        double la = luminancia(a);
        double lb = luminancia(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    static double luminancia(String hex) {
        int rgb = Integer.parseInt(hex.substring(1), 16);
        double r = canal((rgb >> 16) & 0xff);
        double g = canal((rgb >> 8) & 0xff);
        double b = canal(rgb & 0xff);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    static double canal(int c) {
        double s = c / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    // ================================================================== CSS: táctil, foco, movimiento, responsive

    @Test
    void elAreaTactilMinimaEsDe48pxYLaUsanLosControles() {
        assertThat(css).as("token de hit área").containsPattern("--tactil:\\s*48px");
        String selectoresConTactil = reglasQueUsan("var(--tactil)");
        assertThat(selectoresConTactil).as("2.5.5 / Material: botones, campos, navegación y casillas")
                .contains(".boton").contains("input").contains("select").contains("textarea")
                .contains(".nav a").contains(".check");
    }

    @Test
    void elFocoEsVisibleYSeRespetaElMovimientoReducido() {
        assertThat(css).as("2.4.7: foco visible con contorno").containsPattern(":focus-visible\\s*\\{[^}]*outline:\\s*[1-9]");
        // Quitar el contorno sólo vale en <main>: no es un control, recibe el foco por el enlace "Saltar al contenido".
        List<String> sinContorno = new ArrayList<>();
        Matcher regla = Pattern.compile("([^{}]+)\\{([^{}]*)}").matcher(css.replaceAll("/\\*.*?\\*/", ""));
        while (regla.find()) {
            for (String selector : regla.group(1).split(",")) {
                String s = selector.trim();
                if (s.matches(".*:focus(?!-).*") && regla.group(2).matches("(?s).*outline:\\s*(none|0)\\b.*") && !s.equals("main:focus")) {
                    sinContorno.add(s);
                }
            }
        }
        assertThat(sinContorno).as("nunca quitar el contorno de foco de un control sin reemplazo").isEmpty();
        assertThat(css).as("2.3.3: sin animaciones para quien lo pide").contains("@media (prefers-reduced-motion: reduce)");
    }

    @Test
    void elLayoutSeAdaptaAMovilTabletYEscritorio() {
        assertThat(css).as("móvil").containsPattern("@media \\(max-width:\\s*7\\d\\dpx\\)");
        assertThat(css).as("tablet").containsPattern("@media \\((max|min)-width:\\s*(7[6-9]\\d|8\\d\\d)px\\)");
        assertThat(css).as("escritorio").containsPattern("@media \\(min-width:\\s*9\\d\\dpx\\)");
        assertThat(css).as("grillas fluidas").contains("display: grid").containsPattern("display:\\s*flex");
    }

    /** Auditoría: a 740×360 el menú desplegado de admin dejaba "Salir" fuera de alcance (WCAG 1.4.10). */
    @Test
    void elMenuDesplegadoSeDesplazaSiNoEntraEnLaPantalla() {
        Matcher menu = Pattern.compile("\\.nav \\{([^}]*position: absolute[^}]*)}").matcher(css);
        assertThat(menu.find()).as("el menú móvil es un panel absoluto bajo la barra").isTrue();
        assertThat(menu.group(1)).contains("max-height").containsPattern("overflow-y:\\s*auto");
    }

    /** Auditoría: en /admin/importaciones el ejemplo CSV estiraba la grilla a 760 px en un ancho de 360 (WCAG 1.4.10). */
    @Test
    void lasColumnasDeLaGrillaNoSeEstiranPorSuContenido() {
        Matcher grilla = Pattern.compile("\\.grilla-2 \\{[^}]*grid-template-columns:([^;}]*)").matcher(css);
        int reglas = 0;
        while (grilla.find()) {
            reglas++;
            String sinMinmax = grilla.group(1).replaceAll("minmax\\(0,[^)]*\\)", "");
            assertThat(sinMinmax).as("una columna 1fr suelta tiene mínimo auto: crece con un <pre> largo")
                    .doesNotContain("fr");
        }
        assertThat(reglas).isGreaterThanOrEqualTo(2);
    }

    /** Verificación en vivo: en /admin/logistica un style inline forzaba dos columnas y a 360 px la página medía 524. */
    @Test
    void ningunaPlantillaPisaLasColumnasDeUnaGrillaConEstiloEnLinea() {
        List<String> fallas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> doc.select("[style*=grid-template-columns]")
                .forEach(e -> fallas.add(plantilla + ": " + e.tagName() + "." + e.className())));
        assertThat(fallas).as("las columnas van en el CSS, con su media query").isEmpty();
    }

    // ================================================================== simulador de la portada (auditoría)

    static String portadaJs() throws IOException {
        return Files.readString(Path.of("src/main/resources/static/js/portada.js"), StandardCharsets.UTF_8);
    }

    /** M3: los chips son role=radio, así que se espera una sola parada de Tab por grupo y flechas para elegir. */
    @Test
    void losRadiosDelSimuladorSiguenElPatronDeRadiogroup() throws IOException {
        Document inicio = DOCUMENTOS.get("publico/inicio.html");
        for (Element radio : inicio.select("[role=radio]")) {
            assertThat(radio.attr("th:attr")).as("tabindex itinerante: 0 el elegido, -1 los demás " + resumen(radio))
                    .contains("tabindex=");
        }
        assertThat(portadaJs()).contains("ArrowRight").contains("ArrowLeft").contains("tabIndex")
                .as("durante la animación los radios lo avisan").contains("aria-disabled");
    }

    /**
     * M4: una región viva que aparece ya cargada (sacándole hidden) no se anuncia en la mayoría de los lectores.
     * Regla general: ningún role=status / aria-live arranca oculto.
     */
    @Test
    void ningunaRegionVivaArrancaOculta() {
        List<String> problemas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> doc.select("[aria-live][hidden], [role=status][hidden], [role=alert][hidden]")
                .forEach(e -> problemas.add(plantilla + ": " + resumen(e))));
        assertThat(problemas).isEmpty();
    }

    /** M4, M6 y B1: al llegar, el foco va al título de la tarjeta y queda visible; mientras anda, no se pierde. */
    @Test
    void elFocoDelSimuladorNoSePierdeNiQuedaFueraDeLaPantalla() throws IOException {
        Element titulo = DOCUMENTOS.get("publico/inicio.html").selectFirst("#te-esperamos h3");
        assertThat(titulo.attr("tabindex")).as("el título recibe el foco y se lee con su contexto").isEqualTo("-1");
        assertThat(portadaJs()).doesNotContain("preventScroll: true")
                .as("deshabilitar el botón que tiene el foco lo manda al <body>").doesNotContain("llevar.disabled = true");
    }

    /** M7: la bajada del héroe bajaba a 4.24:1 cuando pasaba la mancha lila de la aurora. */
    @Test
    void laBajadaDelHeroeUsaElColorDeTextoPleno() throws IOException {
        String portada = Files.readString(Path.of("src/main/resources/static/css/portada.css"), StandardCharsets.UTF_8);
        Matcher bajada = Pattern.compile("\\.portada-bajada\\s*\\{([^}]*)}").matcher(portada);
        assertThat(bajada.find()).isTrue();
        assertThat(bajada.group(1)).contains("var(--c-texto)").doesNotContain("--c-texto-suave");
    }

    /** Selectores (unidos) de todas las reglas cuyo bloque contiene {@code valor}. */
    static String reglasQueUsan(String valor) {
        StringBuilder sb = new StringBuilder();
        Matcher m = Pattern.compile("([^{}]+)\\{([^{}]*)}").matcher(css.replaceAll("/\\*.*?\\*/", ""));
        while (m.find()) {
            if (m.group(2).contains(valor)) {
                sb.append(m.group(1).trim()).append(" | ");
            }
        }
        return sb.toString();
    }

    static String resumen(Element e) {
        String html = e.outerHtml().replaceAll("\\s+", " ");
        int fin = html.indexOf('>');
        return fin > 0 && fin < 160 ? html.substring(0, fin + 1) : html.substring(0, Math.min(160, html.length())) + "…";
    }


    // ================================================================== auditoría de UI (tanda 8)

    /** M9 (WCAG 1.3.5): los campos de datos propios declaran su propósito para el autocompletado. */
    @Test
    void losCamposDeDatosPropiosDeclaranAutocomplete() {
        List<String> sin = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> {
            for (Element campo : doc.select("input[type=email], input[type=tel], input[name=razonSocial], input[name=emails]")) {
                if (!campo.hasAttr("autocomplete")) {
                    sin.add(plantilla + " → " + resumen(campo));
                }
            }
        });
        assertThat(sin).as("campos de email, teléfono u organización sin autocomplete").isEmpty();
    }

    /** B5 (WCAG 4.1.2): un id del layout no puede repetirse en una plantilla, o getElementById toma el equivocado. */
    @Test
    void ningunaPlantillaRepiteUnIdDelLayout() {
        Set<String> delLayout = new java.util.HashSet<>(DOCUMENTOS.get("fragmentos/layout.html").select("[id]").eachAttr("id"));
        // El <main id="contenido"> del layout es un hueco (th:replace): lo reemplaza el <main> de cada página.
        delLayout.remove("contenido");
        List<String> repetidos = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> {
            if (!plantilla.equals("fragmentos/layout.html")) {
                doc.select("[id]").forEach(e -> {
                    if (delLayout.contains(e.id())) {
                        repetidos.add(plantilla + " → #" + e.id());
                    }
                });
            }
        });
        assertThat(repetidos).isEmpty();
    }

    /** E1 (WCAG 1.3.1): en cada página el primer título es el h1. */
    @Test
    void ningunSubtituloApareceAntesDelTituloPrincipal() {
        List<String> mal = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> {
            Element main = doc.selectFirst("main");
            Element primero = main == null ? null : main.selectFirst("h1, h2, h3, h4, h5, h6");
            if (esPagina(plantilla) && main != null && main.selectFirst("h1") != null && !primero.tagName().equals("h1")) {
                mal.add(plantilla + " → " + primero.tagName() + " \"" + primero.text() + "\"");
            }
        });
        assertThat(mal).isEmpty();
    }

    /** E4: un emoji en el texto se lee en voz alta ("camión, zzz"); va dentro de un elemento aria-hidden. */
    @Test
    void losEmojisDecorativosNoLosLeeElLector() {
        Pattern emoji = Pattern.compile("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}]");
        List<String> leidos = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> doc.select("body *").forEach(e -> {
            if (!e.tagName().equals("script") && emoji.matcher(e.ownText()).find()
                    && e.closest("[aria-hidden=true]") == null) {
                leidos.add(plantilla + " → " + e.ownText());
            }
        }));
        assertThat(leidos).isEmpty();
    }

    /** E6: la portada tiene su propia hoja; también se revisa. */
    static String hoja(String nombre) {
        try {
            return Files.readString(CSS.resolveSibling(nombre), StandardCharsets.UTF_8).replaceAll("/\\*.*?\\*/", "");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Las declaraciones de la primera regla cuyo selector es exactamente ese, dentro del texto dado. */
    static String regla(String texto, String selector) {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(selector) + "\\s*\\{([^}]*)}").matcher(texto);
        assertThat(m.find()).as("existe la regla " + selector).isTrue();
        return m.group(1);
    }

    static String media(String texto, String condicion) {
        int i = texto.indexOf("@media " + condicion);
        assertThat(i).as("existe @media " + condicion).isNotNegative();
        int nivel = 0, j = texto.indexOf('{', i);
        for (int k = j; k < texto.length(); k++) {
            nivel += texto.charAt(k) == '{' ? 1 : texto.charAt(k) == '}' ? -1 : 0;
            if (nivel == 0) {
                return texto.substring(j + 1, k);
            }
        }
        throw new AssertionError("@media sin cerrar");
    }

    @Test
    void lasTablasApiladasNoSeDesbordanEnElCelular() {
        String movil = media(css, "(max-width: 700px)");
        assertThat(regla(movil, "table.apilable, table.apilable tbody")).as("M2: sin ancho de tabla").contains("display: block");
        assertThat(regla(movil, "table.apilable td > *")).contains("overflow-wrap: anywhere").contains("min-width: 0");
    }

    @Test
    void lasAyudasEstanAsociadasAlCampoYSeCierranConEscape() throws IOException {
        List<String> sueltas = new ArrayList<>();
        DOCUMENTOS.forEach((plantilla, doc) -> doc.select(".tip-texto").forEach(t -> {
            if (!t.hasAttr("id") && !t.hasAttr("data-ayuda-de")) {
                sueltas.add(plantilla + " → " + t.text());
            }
        }));
        assertThat(sueltas).as("B8: aria-describedby necesita un id").isEmpty();
        assertThat(regla(css, ".tip.cerrado .tip-texto")).as("WCAG 1.4.13").contains("visibility: hidden");
        assertThat(Files.readString(Path.of("src/main/resources/static/js/donatrack.js"), StandardCharsets.UTF_8))
                .contains("'Escape'").contains("cerrado");
    }

    @Test
    void conMovimientoReducidoElFlujoSeRedibujaAlCambiarDeTamanio() throws IOException {
        String js = Files.readString(Path.of("src/main/resources/static/js/portada.js"), StandardCharsets.UTF_8);
        assertThat(js).as("B2: medir() borra el canvas y sin animación nadie lo vuelve a pintar")
                .doesNotContain("addEventListener('resize', medir)");
    }

    @Test
    void enPantallasAngostasLaTarjetaFinalHaceCrecerLaEscena() {
        String angosta = media(hoja("portada.css"), "(max-width: 860px)");
        assertThat(regla(angosta, ".te-esperamos")).as("M5: en el flujo, no centrada en absoluto")
                .contains("position: relative").contains("transform: none");
    }

    @Test
    void laPortadaRespetaElAreaTactilYNoExponeLaSedeOculta() {
        String portada = hoja("portada.css");
        assertThat(regla(portada, ".chip-cat")).as("E3: chips de 48 px").contains("min-height: var(--tactil)");
        assertThat(regla(portada, ".vista-sede")).as("B7: la sede no elegida sale del árbol de accesibilidad").contains("visibility: hidden");
        assertThat(regla(portada, ".vista-sede.activa")).contains("visibility: visible");
    }

    @Test
    void losPanelesDeLaPortadaQuedanTranslucidosYElCartelNoTapaAGoogle() {
        String portada = hoja("portada.css");
        assertThat(regla(portada, ".flujo")).as("E2: no pisar el fondo translúcido").doesNotContain("background");
        assertThat(regla(portada, ".simulador")).doesNotContain("background");
        assertThat(regla(portada, ".cartel-sede")).as("E5: la etiqueta de Street View va arriba a la izquierda")
                .contains("right:").doesNotContain("left:");
    }

    /** B8: a 360 px el botón nativo y "Sin archivos seleccionados" no entran y el texto quedaba "Si…os". */
    @Test
    void enElCelularElNombreDelArchivoSeMuestraCompletoDebajoDelBoton() throws IOException {
        String movil = media(css, "(max-width: 700px)");
        assertThat(regla(movil, "input[type=file]")).as("el texto nativo truncado no se muestra").contains("color: transparent");
        assertThat(regla(movil, ".archivo-elegido")).contains("display: block").contains("overflow-wrap: anywhere");
        assertThat(regla(css, ".archivo-elegido")).as("en escritorio alcanza el texto nativo").contains("display: none");
        assertThat(Files.readString(Path.of("src/main/resources/static/js/donatrack.js"), StandardCharsets.UTF_8))
                .contains("archivo-elegido").contains("input[type=file]");
    }
}
