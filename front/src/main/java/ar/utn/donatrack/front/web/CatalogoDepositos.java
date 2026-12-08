package ar.utn.donatrack.front.web;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.api.ErrorApi;
import ar.utn.donatrack.front.api.ServicioNoDisponible;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Depósitos de UTN Solidaria tal como los publica Logística (único catálogo del sistema), más lo que sólo le
 * importa a la vista: el Street View de la entrada de cada sede. Si Logística no responde, la lista queda vacía y
 * las páginas no inventan sedes.
 */
@Component
public class CatalogoDepositos {

    /**
     * Vistas oficiales de Google Maps ("Compartir → Insertar un mapa") frente a la puerta de cada sede: Av. Medrano 942
     * (fachada con las tres puertas) y Mozart 2391 (entrada principal del Campus).
     */
    private static final Map<String, String> VISTAS_CALLE = Map.of(
            "MEDRANO", vista("Vq4K4c7RHgKwdTeLtoCxkA", -34.59864, -58.4202877, 78, 8),
            "MOZART", vista("V2rsbPJrQA9Qs_Szr7IOhQ", -34.6600064, -58.4682901, 42, 4));

    public record Deposito(String codigo, String nombre, String direccion, String barrio, String vistaCalle) {
    }

    private final Apis apis;

    public CatalogoDepositos(Apis apis) {
        this.apis = apis;
    }

    public List<Deposito> todos() {
        try {
            return apis.logistica().lista("/api/publico/depositos").stream().map(CatalogoDepositos::deposito).toList();
        } catch (ServicioNoDisponible | ErrorApi e) {
            return List.of();
        }
    }

    private static Deposito deposito(Map<String, Object> d) {
        String codigo = String.valueOf(d.get("codigo"));
        return new Deposito(codigo, String.valueOf(d.get("nombre")), String.valueOf(d.get("direccion")),
                String.valueOf(d.get("barrio")), VISTAS_CALLE.get(codigo));
    }

    private static String vista(String panorama, double latitud, double longitud, int rumbo, int inclinacion) {
        return "https://www.google.com/maps/embed?pb=!4v1733600000000!6m8!1m7!1s" + panorama + "!2m2!1d" + latitud
                + "!2d" + longitud + "!3f" + rumbo + "!4f" + inclinacion + "!5f0.7820865974627469";
    }
}
