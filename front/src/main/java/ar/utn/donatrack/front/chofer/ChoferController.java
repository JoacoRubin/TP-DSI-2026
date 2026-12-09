package ar.utn.donatrack.front.chofer;

import ar.utn.donatrack.front.api.Apis;
import ar.utn.donatrack.front.api.ErrorApi;
import ar.utn.donatrack.front.api.ServicioNoDisponible;
import ar.utn.donatrack.front.web.Avisos;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.UUID;

/**
 * Vista móvil del chofer: emula la "aplicación móvil" (alternativa elegida para el monitoreo):
 * inicia la ruta y reporta su geolocalización mientras la ruta está activa.
 */
@Controller
@RequestMapping("/chofer")
class ChoferController {

    private final Apis apis;

    ChoferController(Apis apis) {
        this.apis = apis;
    }

    @GetMapping
    String rutas(Model model) {
        try {
            model.addAttribute("rutas", apis.logistica().lista("/api/chofer/rutas"));
        } catch (ServicioNoDisponible e) {
            Avisos.error(model, e.getMessage()); // sin "no tenés rutas": no sabemos si tiene
        }
        return "chofer/rutas";
    }

    private static final java.time.ZoneId ZONA = java.time.ZoneId.of("America/Argentina/Buenos_Aires");

    @GetMapping("/rutas/{id}")
    String ruta(@PathVariable UUID id, Model model) {
        Map<String, Object> ruta = apis.logistica().get("/api/rutas/{id}", id);
        model.addAttribute("ruta", ruta);
        // Ruta de un día futuro: el chofer puede adelantarla, pero lo tiene que confirmar sabiendo la fecha.
        Object fecha = ruta.get("fecha");
        boolean adelantada = fecha != null && java.time.LocalDate.parse(fecha.toString()).isAfter(java.time.LocalDate.now(ZONA));
        model.addAttribute("adelantada", adelantada);
        String efecto = "Las entregas pasan a 'En traslado' y avisamos a entidades y donantes.";
        model.addAttribute("confirmacionInicio", adelantada
                ? "Esta ruta está planificada para el " + java.time.LocalDate.parse(fecha.toString())
                        .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ". ¿La iniciás hoy igual? " + efecto
                : "Al iniciar, " + efecto.substring(0, 1).toLowerCase() + efecto.substring(1));
        model.addAttribute("entregasPorId", apis.logistica().lista("/api/rutas/{id}/entregas", id).stream()
                .collect(java.util.stream.Collectors.toMap(e -> e.get("id"), e -> e)));
        return "chofer/ruta";
    }

    @PostMapping("/rutas/{id}/inicio")
    String iniciar(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean adelantar, RedirectAttributes ra) {
        try {
            apis.logistica().post("/api/rutas/{id}/inicio?adelantar={a}", null, id, adelantar);
            Avisos.exito(ra, "¡Ruta iniciada! Avisamos a las entidades y donantes. Mantené esta pantalla abierta para compartir tu ubicación.");
        } catch (ErrorApi e) {
            Avisos.error(ra, e);
        }
        return "redirect:/chofer/rutas/" + id;
    }

    @PostMapping("/entregas/{id}/no-recibida")
    String noRecibida(@PathVariable UUID id, @RequestParam UUID rutaId, @RequestParam String motivo, RedirectAttributes ra) {
        try {
            apis.logistica().post("/api/entregas/{id}/no-recibida", Map.of("motivo", motivo), id);
            Avisos.exito(ra, "Registramos la entrega como no recibida");
        } catch (ErrorApi e) {
            Avisos.error(ra, e);
        }
        return "redirect:/chofer/rutas/" + rutaId;
    }
}
