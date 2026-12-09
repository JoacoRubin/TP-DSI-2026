package ar.utn.donatrack.autenticacion.usuarios.infrastructure.web;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría H-03: POST /api/usuarios/lote con [null] daba 500 (NullPointerException en el controlador). */
class LoteConNulosTest {

    @Test
    void unaCuentaNulaEnElLoteSeRechazaAlValidar() {
        Method registrarLote = Arrays.stream(UsuariosController.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("registrarLote")).findFirst().orElseThrow();
        List<Object> lote = Arrays.asList((Object) null);

        var violaciones = Validation.buildDefaultValidatorFactory().getValidator().forExecutables()
                .validateParameters(org.mockito.Mockito.mock(UsuariosController.class), registrarLote, new Object[]{lote, (Authentication) null});

        assertThat(violaciones).extracting(v -> v.getPropertyPath().toString()).anyMatch(p -> p.contains("[0]"));
    }
}
