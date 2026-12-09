package ar.utn.donatrack.logistica.compartido.infrastructure;

import ar.utn.donatrack.contratos.errores.RecursoNoEncontradoException;
import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import ar.utn.donatrack.soporte.archivos.FormatoImagen;
import ar.utn.donatrack.soporte.ilustraciones.IlustracionesDemo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** Fotos de las entregas recibidas. En producción: object storage (S3/GCS) + CDN. */
@Component
public class AlmacenFotos {

    private static final long MAXIMO_BYTES = 5 * 1024 * 1024;
    private final Path directorio;

    AlmacenFotos(@Value("${donatrack.fotos.directorio:./data/logistica/fotos}") String directorio) throws IOException {
        this.directorio = Files.createDirectories(Path.of(directorio)).toAbsolutePath().normalize();
    }

    private record Validado(byte[] contenido, FormatoImagen formato) {
    }

    public List<String> guardar(List<MultipartFile> archivos) {
        List<String> urls = new ArrayList<>();
        if (archivos == null) {
            return urls;
        }
        List<Validado> validados = new ArrayList<>();
        for (MultipartFile a : archivos) {
            if (a == null || a.isEmpty()) {
                continue;
            }
            if (a.getSize() > MAXIMO_BYTES) {
                throw new ReglaDeNegocioException("Cada imagen debe pesar menos de 5 MB");
            }
            byte[] contenido;
            try {
                contenido = a.getBytes();
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer la imagen", e);
            }
            // El formato lo decide el CONTENIDO (magic bytes), no el Content-Type que declara el cliente.
            FormatoImagen formato = FormatoImagen.detectar(contenido)
                    .orElseThrow(() -> new ReglaDeNegocioException("El archivo no es una imagen JPG, PNG o WEBP"));
            validados.add(new Validado(contenido, formato));
        }
        // Se escribe recién cuando TODAS son válidas: una foto falsa no deja publicadas a las anteriores.
        for (Validado v : validados) {
            String nombre = UUID.randomUUID() + v.formato().extension();
            try {
                Files.write(directorio.resolve(nombre), v.contenido());
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo guardar la imagen", e);
            }
            urls.add("/api/fotos/" + nombre);
        }
        return urls;
    }

    /**
     * Guarda las fotos y se las pasa a {@code uso}; si el caso de uso falla (entrega cancelada, otra persona ya la
     * confirmó...), las borra: el 422 no deja archivos huérfanos publicados.
     */
    public <T> T guardarPara(List<MultipartFile> archivos, Function<List<String>, T> uso) {
        List<String> urls = guardar(archivos);
        try {
            return uso.apply(urls);
        } catch (RuntimeException e) {
            for (String url : urls) {
                try {
                    Files.deleteIfExists(directorio.resolve(url.substring(url.lastIndexOf('/') + 1)));
                } catch (IOException borrado) {
                    e.addSuppressed(borrado);
                }
            }
            throw e;
        }
    }

    /**
     * Usado por los datos demo: la foto real del artículo entregado o, si no hay, la escena ilustrada de
     * {@link #guardarSvg}. {@code base} es el nombre sin extensión; la extensión la decide qué se guardó.
     */
    public String guardarFotoDemo(String base, String subcategoria, String color) {
        var foto = IlustracionesDemo.fotoReal(subcategoria);
        if (foto.isEmpty()) {
            return guardarSvg(base + ".svg", subcategoria, color);
        }
        try {
            Files.write(directorio.resolve(base + ".jpg"), foto.get());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return "/api/fotos/" + base + ".jpg";
    }

    /**
     * Usado por los datos demo: una ilustración de la entrega (lo entregado, el camión y la entidad) con el rótulo de lo
     * entregado. El texto se escapa: un SVG abierto directamente ejecuta los scripts que contenga.
     */
    public String guardarSvg(String nombre, String texto, String color) {
        String rotulo = IlustracionesDemo.escapar(texto);
        String tinte = color.matches("#[0-9a-fA-F]{6}") ? color : "#0b4a8b";
        String svg = """
                <svg xmlns="http://www.w3.org/2000/svg" width="640" height="420" viewBox="0 0 640 420">
                  <title>Entrega de %2$s</title>
                  <rect width="640" height="420" fill="%1$s"/>
                  <rect x="0" y="300" width="640" height="120" fill="#000000" opacity=".12"/>
                  <path d="M40 300h560" stroke="#ffffff" stroke-opacity=".35" stroke-width="3" stroke-dasharray="14 12"/>
                  <g transform="translate(28 122) scale(.88)">%3$s</g>
                  <g transform="translate(250 210)">
                    <rect x="0" y="0" width="130" height="70" rx="8" fill="#ffffff"/>
                    <path d="M130 18h38l24 28v24h-62z" fill="#e2e8f0"/>
                    <circle cx="34" cy="76" r="14" fill="#1e293b"/><circle cx="34" cy="76" r="6" fill="#e2e8f0"/>
                    <circle cx="156" cy="76" r="14" fill="#1e293b"/><circle cx="156" cy="76" r="6" fill="#e2e8f0"/>
                    <text x="65" y="42" font-family="system-ui, sans-serif" font-weight="800" font-size="17" text-anchor="middle" fill="%1$s">DonaTrack</text>
                  </g>
                  <g transform="translate(480 150)">
                    <path d="M0 50 L50 14 L100 50 V150 H0 Z" fill="#ffffff"/>
                    <rect x="38" y="100" width="24" height="50" rx="3" fill="%1$s"/>
                    <rect x="12" y="66" width="20" height="18" rx="2" fill="#e2e8f0"/>
                    <rect x="68" y="66" width="20" height="18" rx="2" fill="#e2e8f0"/>
                  </g>
                  <rect x="40" y="340" width="560" height="56" rx="4" fill="#ffffff"/>
                  <text x="320" y="377" font-family="system-ui, sans-serif" font-weight="700" font-size="24" text-anchor="middle" fill="#0f172a">%2$s</text>
                </svg>""".formatted(tinte, rotulo, IlustracionesDemo.objeto(texto));
        try {
            Files.writeString(directorio.resolve(nombre), svg, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return "/api/fotos/" + nombre;
    }

    public Path resolver(String nombre) {
        Path p = directorio.resolve(nombre).normalize();
        if (!p.startsWith(directorio) || !Files.isRegularFile(p)) {
            throw new RecursoNoEncontradoException("No existe esa imagen"); // 404: no es una regla de negocio
        }
        return p;
    }
}
