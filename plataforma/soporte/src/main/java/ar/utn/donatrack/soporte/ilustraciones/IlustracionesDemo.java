package ar.utn.donatrack.soporte.ilustraciones;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fotos e ilustraciones de los artículos donados, para las fotos de los datos demo (bienes en Donaciones y entregas en
 * Logística). Cada artículo tiene su dibujo en {@code /ilustraciones/<clave>.svg}: un fragmento SVG (sin raíz
 * {@code <svg>}) dibujado en una caja de 240×200 con el piso en y=200, para poder ubicarlo en cualquier escena.
 * Un artículo sin dibujo se muestra como una caja de cartón.
 */
public final class IlustracionesDemo {

    private static final String CAJA = "caja";
    private static final Map<String, Optional<String>> DIBUJOS = new ConcurrentHashMap<>();

    private IlustracionesDemo() {
    }

    /** "Lápices y lapiceras" → "lapices-y-lapiceras". Sólo letras, números y guiones: no puede salir del directorio. */
    public static String clave(String nombre) {
        if (nombre == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    public static boolean tieneDibujo(String subcategoria) {
        return dibujo(clave(subcategoria)).isPresent();
    }

    /** El dibujo del artículo como grupo SVG, con el trazo grafito que comparten todos. */
    public static String objeto(String subcategoria) {
        String clave = clave(subcategoria);
        Optional<String> dibujo = dibujo(clave);
        if (dibujo.isEmpty()) {
            clave = CAJA;
            dibujo = dibujo(CAJA);
        }
        return "<g data-objeto=\"" + clave + "\" stroke=\"#1c2430\" stroke-width=\"3\" stroke-linejoin=\"round\""
                + " stroke-linecap=\"round\">" + dibujo.orElseThrow() + "</g>";
    }

    /**
     * La foto de un bien tal como llega al depósito: el artículo sobre la mesa de recepción. La descripción va sólo
     * en el título (lo que leen los lectores de pantalla), siempre escapada: un SVG abierto solo ejecuta scripts.
     */
    public static String fotoDeBien(String subcategoria, String descripcion) {
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="640" height="420" viewBox="0 0 640 420">
                  <title>%s</title>
                  <rect width="640" height="420" fill="#e8eef6"/>
                  <rect y="330" width="640" height="90" fill="#d8b07c"/>
                  <path d="M0 330 H640" stroke="#b5854b" stroke-width="4"/>
                  <ellipse cx="320" cy="332" rx="190" ry="14" fill="#1c2430" opacity=".14"/>
                  <g transform="translate(128 12) scale(1.6)">%s</g>
                </svg>""".formatted(escapar(descripcion), objeto(subcategoria));
    }

    /**
     * La foto real del artículo ({@code /fotos-demo/<clave>.jpg}, de Wikimedia Commons; ver CREDITOS.md en esa
     * carpeta), o vacío si no hay una: en ese caso se usa la ilustración.
     */
    public static Optional<byte[]> fotoReal(String subcategoria) {
        String clave = clave(subcategoria);
        if (clave.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream in = IlustracionesDemo.class.getResourceAsStream("/fotos-demo/" + clave + ".jpg")) {
            return in == null ? Optional.empty() : Optional.of(in.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String escapar(String texto) {
        return texto == null ? "" : texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    private static Optional<String> dibujo(String clave) {
        if (clave.isEmpty()) {
            return Optional.empty();
        }
        return DIBUJOS.computeIfAbsent(clave, c -> {
            try (InputStream in = IlustracionesDemo.class.getResourceAsStream("/ilustraciones/" + c + ".svg")) {
                return in == null ? Optional.empty() : Optional.of(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }
}
