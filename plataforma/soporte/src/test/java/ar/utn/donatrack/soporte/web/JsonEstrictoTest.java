package ar.utn.donatrack.soporte.web;

import ar.utn.donatrack.contratos.depositos.Deposito;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Auditoría H-07 y B-15: un enum se aceptaba por su número ("deposito":1 era MOZART: reordenar el enum cambiaría
 * de sede a los clientes) y un decimal se truncaba en silencio en un entero ("cantidad":2.7 guardaba 2).
 */
class JsonEstrictoTest {

    record Pedido(Deposito deposito, int cantidad) {
    }

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, WebAutoConfiguration.class));

    @Test
    void unEnumPorNumeroOUnDecimalEnUnEnteroSeRechazan() {
        contexto.run(c -> {
            ObjectMapper json = c.getBean(ObjectMapper.class);
            assertThatThrownBy(() -> json.readValue("{\"deposito\":1,\"cantidad\":1}", Pedido.class))
                    .isInstanceOf(InvalidFormatException.class);
            assertThatThrownBy(() -> json.readValue("{\"deposito\":\"MEDRANO\",\"cantidad\":2.7}", Pedido.class))
                    .isInstanceOf(InvalidFormatException.class);
            assertThat(json.readValue("{\"deposito\":\"MOZART\",\"cantidad\":3}", Pedido.class))
                    .isEqualTo(new Pedido(Deposito.MOZART, 3));
        });
    }
}
