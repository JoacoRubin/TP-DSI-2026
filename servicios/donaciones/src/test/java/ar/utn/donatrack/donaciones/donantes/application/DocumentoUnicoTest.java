package ar.utn.donatrack.donaciones.donantes.application;

import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import ar.utn.donatrack.contratos.notificaciones.MedioNotificacion;
import ar.utn.donatrack.donaciones.EnMemoria;
import ar.utn.donatrack.donaciones.compartido.application.AltaDeCuenta;
import ar.utn.donatrack.donaciones.compartido.application.Enlaces;
import ar.utn.donatrack.donaciones.donantes.domain.Documento;
import ar.utn.donatrack.donaciones.donantes.domain.Genero;
import ar.utn.donatrack.donaciones.donantes.domain.MediosContacto;
import ar.utn.donatrack.donaciones.donantes.domain.Representante;
import ar.utn.donatrack.donaciones.donantes.domain.TipoDocumento;
import ar.utn.donatrack.donaciones.donantes.domain.TipoPersonaJuridica;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static ar.utn.donatrack.donaciones.Fixtures.AHORA;
import static ar.utn.donatrack.donaciones.Fixtures.direccion;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Informe de pruebas (problema 3): se podían registrar dos personas con el mismo DNI (sólo se validaba el
 * email). El enunciado pide justamente evitar la duplicación de registros.
 */
class DocumentoUnicoTest {

    private final EnMemoria.Donantes donantes = new EnMemoria.Donantes();
    private final AltaDeCuenta alta = new AltaDeCuenta(new EnMemoria.CuentasFalsas(), new EnMemoria.NotificadorFalso(), new Enlaces("http://front"));
    private final Clock reloj = Clock.fixed(AHORA, ZoneOffset.UTC);
    private final RegistrarPersonaHumana humanas = new RegistrarPersonaHumana(donantes, alta, reloj);
    private final RegistrarPersonaJuridica juridicas = new RegistrarPersonaJuridica(donantes, alta, reloj);

    private static MediosContacto contacto() {
        return new MediosContacto("p-" + UUID.randomUUID() + "@mail.com", null, null, MedioNotificacion.EMAIL);
    }

    private static RegistrarPersonaHumana.Comando persona(TipoDocumento tipo, String numero) {
        return new RegistrarPersonaHumana.Comando("Ana", "Pérez", 34, new Documento(tipo, numero), Genero.FEMENINO,
                direccion(), contacto(), "Segura123!", false);
    }

    private static RegistrarPersonaJuridica.Comando empresa(String cuit) {
        return new RegistrarPersonaJuridica.Comando("Arcos S.A.", TipoPersonaJuridica.EMPRESA, "Gastronomía",
                new Documento(TipoDocumento.CUIT, cuit), direccion(), contacto(),
                List.of(new Representante("Laura", "laura@arcos.com")), "Segura123!");
    }

    @Test
    void noSeRegistraUnaSegundaPersonaConElMismoDni() {
        humanas.ejecutar(persona(TipoDocumento.DNI, "32098596"));

        assertThatThrownBy(() -> humanas.ejecutar(persona(TipoDocumento.DNI, "32098596")))
                .isInstanceOf(ar.utn.donatrack.contratos.errores.ConflictoException.class) // 409 (auditoría M-04)
                .hasMessageContaining("documento");
        assertThat(donantes.datos).hasSize(1);
    }

    @Test
    void noSeRegistraUnaSegundaOrganizacionConElMismoCuit() {
        juridicas.ejecutar(empresa("30-71234567-8"));

        assertThatThrownBy(() -> juridicas.ejecutar(empresa("30-71234567-8")))
                .isInstanceOf(ar.utn.donatrack.contratos.errores.ConflictoException.class);
    }

    @Test
    void elMismoNumeroEnOtroTipoDeDocumentoNoEsDuplicado() {
        humanas.ejecutar(persona(TipoDocumento.DNI, "32098596"));

        assertThatCode(() -> humanas.ejecutar(persona(TipoDocumento.PASAPORTE, "32098596"))).doesNotThrowAnyException();
    }
}
