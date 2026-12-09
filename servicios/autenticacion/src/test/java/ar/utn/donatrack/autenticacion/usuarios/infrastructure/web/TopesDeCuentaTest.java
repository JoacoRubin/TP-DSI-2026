package ar.utn.donatrack.autenticacion.usuarios.infrastructure.web;

import ar.utn.donatrack.autenticacion.usuarios.domain.Rol;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría H-12: un nombre de 10.001 caracteres terminaba en un 409 "ya está registrado" en vez de un 400. */
class TopesDeCuentaTest {

    @Test
    void losTextosMasLargosQueSuColumnaSonUn400ConCampo() {
        String largo = "a".repeat(256);
        var cuenta = new UsuariosController.NuevoUsuarioRequest("ana@donatrack.org", largo, Rol.DONANTE, largo, largo, largo);

        var campos = Validation.buildDefaultValidatorFactory().getValidator().validate(cuenta).stream()
                .map(v -> v.getPropertyPath().toString()).toList();

        assertThat(campos).containsExactlyInAnyOrder("nombre", "perfil", "referencia", "clave");
    }
}
