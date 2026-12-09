package ar.utn.donatrack.donaciones.donaciones.infrastructure.web;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría H-06: Jackson convierte 1e309 en Infinity y @Positive lo aceptaba; tampoco había un máximo razonable. */
class LimitesDeBienesTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<String> camposInvalidos(Double peso, Double volumen) {
        var bien = new DonacionesController.BienRequest("Silla", UUID.randomUUID(), 1, null, null, null, null, peso, volumen);
        return validador.validate(bien).stream().map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void unPesoOVolumenInfinitoONoNumericoSeRechaza() {
        assertThat(camposInvalidos(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY)).containsExactlyInAnyOrder("pesoKg", "volumenM3");
        assertThat(camposInvalidos(Double.NaN, Double.NaN)).containsExactlyInAnyOrder("pesoKg", "volumenM3");
    }

    @Test
    void unValorFinitoPeroAbsurdoTambien() {
        assertThat(camposInvalidos(1e300, 1e300)).containsExactlyInAnyOrder("pesoKg", "volumenM3");
        assertThat(camposInvalidos(30_001.0, 100.5)).containsExactlyInAnyOrder("pesoKg", "volumenM3");
    }

    @Test
    void losValoresRazonablesPasan() {
        assertThat(camposInvalidos(30_000.0, 100.0)).isEmpty();
        assertThat(camposInvalidos(null, null)).isEmpty();
    }
}
