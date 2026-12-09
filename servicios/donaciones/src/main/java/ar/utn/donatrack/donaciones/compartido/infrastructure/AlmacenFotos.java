package ar.utn.donatrack.donaciones.compartido.infrastructure;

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
import java.util.UUID;

/** Almacenamiento local de fotos de bienes. En la nube se reemplaza por un object storage (S3/GCS). */
@Component
public class AlmacenFotos {

    private static final long MAXIMO_BYTES = 5 * 1024 * 1024;
    private final Path directorio;

    AlmacenFotos(@Value("${donatrack.fotos.directorio:./data/donaciones/fotos}") String directorio) throws IOException {
        this.directorio = Files.createDirectories(Path.of(directorio)).toAbsolutePath().normalize();
    }

    /** El formato se decide por el CONTENIDO (magic bytes), no por el Content-Type que declara el cliente. */
    public String guardar(MultipartFile archivo) {
        if (archivo.getSize() > MAXIMO_BYTES) {
            throw new ReglaDeNegocioException("La imagen supera los 5 MB");
        }
        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la imagen", e);
        }
        FormatoImagen formato = FormatoImagen.detectar(contenido)
                .orElseThrow(() -> new ReglaDeNegocioException("El archivo no es una imagen JPG, PNG o WEBP"));
        String nombre = UUID.randomUUID() + formato.extension();
        try {
            Files.write(directorio.resolve(nombre), contenido);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la imagen", e);
        }
        return nombre;
    }

    /**
     * Usado por los datos demo: la foto real del artículo o, si no hay, su ilustración (ver {@link IlustracionesDemo}).
     * La extensión la decide qué se guardó; {@code base} es el nombre sin extensión.
     */
    public String guardarFotoDemo(String base, String subcategoria, String descripcion) {
        var foto = IlustracionesDemo.fotoReal(subcategoria);
        String nombre = base + (foto.isPresent() ? ".jpg" : ".svg");
        try {
            if (foto.isPresent()) {
                Files.write(directorio.resolve(nombre), foto.get());
            } else {
                Files.writeString(directorio.resolve(nombre), IlustracionesDemo.fotoDeBien(subcategoria, descripcion),
                        StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la foto demo", e);
        }
        return "/api/fotos/" + nombre;
    }

    /** Resuelve el archivo evitando path traversal ("../../etc/passwd"). */
    public Path resolver(String nombre) {
        Path p = directorio.resolve(nombre).normalize();
        if (!p.startsWith(directorio) || !Files.isRegularFile(p)) {
            throw new RecursoNoEncontradoException("No existe esa imagen"); // 404: no es una regla de negocio
        }
        return p;
    }
}
