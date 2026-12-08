package ar.utn.donatrack.contratos.depositos;

import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DepositoTest {

    @Test
    void lasDosSedesDeLaUtnFrbaSonDepositos() {
        assertThat(Deposito.values()).containsExactly(Deposito.MEDRANO, Deposito.MOZART);
        assertThat(Deposito.MEDRANO.direccion()).isEqualTo("Av. Medrano 951");
        assertThat(Deposito.MOZART.direccion()).isEqualTo("Mozart 2300");
        assertThat(Deposito.MOZART.latitud()).isLessThan(Deposito.MEDRANO.latitud()); // Villa Lugano queda al sur de Almagro
    }

    /** Datos guardados y mensajes en vuelo de antes de los dos depósitos no traen el campo: eran todos de Medrano. */
    @Test
    void sinDepositoSeAsumeMedranoLaSedeHistorica() {
        assertThat(Deposito.oHistorico(null)).isEqualTo(Deposito.MEDRANO);
        assertThat(Deposito.oHistorico(Deposito.MOZART)).isEqualTo(Deposito.MOZART);
        assertThat(Deposito.desde(null)).isEqualTo(Deposito.MEDRANO);
        assertThat(Deposito.desde("  ")).isEqualTo(Deposito.MEDRANO);
        assertThat(Deposito.desde("mozart")).isEqualTo(Deposito.MOZART);
    }

    @Test
    void unDepositoInexistenteSeRechazaConMensajeClaro() {
        assertThatThrownBy(() -> Deposito.desde("Pacheco"))
                .isInstanceOf(ReglaDeNegocioException.class).hasMessageContaining("Pacheco");
    }
}
