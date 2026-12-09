package ar.utn.donatrack.donaciones.donantes.domain;

import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Auditoría B-11: "20-12345678-9" se aceptaba aunque el dígito verificador correcto es 6. */
class DocumentoTest {

    @Test
    void unCuitIngresadoConElDigitoVerificadorMalSeRechaza() {
        assertThatThrownBy(() -> Documento.ingresado(TipoDocumento.CUIT, "20-12345678-9"))
                .isInstanceOf(ReglaDeNegocioException.class).hasMessageContaining("dígito verificador");
        assertThatThrownBy(() -> Documento.ingresado(TipoDocumento.CUIL, "20123456789"))
                .isInstanceOf(ReglaDeNegocioException.class);
    }

    @Test
    void unCuitIngresadoValidoSeAcepta() {
        assertThat(Documento.ingresado(TipoDocumento.CUIT, "20-12345678-6").numero()).isEqualTo("20123456786");
        assertThat(Documento.ingresado(TipoDocumento.CUIT, "30-71234567-1").numero()).isEqualTo("30712345671");
        assertThat(Documento.ingresado(TipoDocumento.DNI, "12.345.678").numero()).isEqualTo("12345678");
    }

    @Test
    void loQueYaEstaGuardadoSeSigueLeyendoAunqueSuDigitoNoCierre() {
        // Datos registrados antes de la validación: leerlos no puede romper la consulta del donante.
        assertThat(new Documento(TipoDocumento.CUIT, "30-12345678-9").numero()).isEqualTo("30123456789");
    }
}
