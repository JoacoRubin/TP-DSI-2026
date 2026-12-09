package ar.utn.donatrack.logistica.compartido.infrastructure.web;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría H-06: la carga de un camión aceptaba 1e309 (Infinity), que después viajaba al planificador. */
class LimitesDeCamionesTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<String> camposInvalidos(double volumen, double altura, double carga) {
        var camion = new LogisticaController.CamionRequest("AB123CD", volumen, altura, carga, true, null);
        return validador.validate(camion).stream().map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void valoresInfinitosNoNumericosOAbsurdosSeRechazan() {
        assertThat(camposInvalidos(Double.POSITIVE_INFINITY, Double.NaN, 1e300)).containsExactlyInAnyOrder("volumenM3", "alturaM", "cargaKg");
        assertThat(camposInvalidos(121, 5.1, 40_001)).containsExactlyInAnyOrder("volumenM3", "alturaM", "cargaKg");
    }

    @Test
    void unCamionRealPasa() {
        assertThat(camposInvalidos(120, 5, 40_000)).isEmpty();
    }
}
