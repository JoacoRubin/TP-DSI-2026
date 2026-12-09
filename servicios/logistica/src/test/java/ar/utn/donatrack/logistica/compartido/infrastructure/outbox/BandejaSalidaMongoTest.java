package ar.utn.donatrack.logistica.compartido.infrastructure.outbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** La bandeja de salida sobre Mongo: guarda, actualiza y devuelve los pendientes en orden de inserción. */
@DataMongoTest(properties = "de.flapdoodle.mongodb.embedded.database-dir=target/mongo-test-outbox") // otro contexto => otro mongod
@Import(BandejaSalidaMongo.class)
class BandejaSalidaMongoTest {

    @Autowired
    BandejaSalidaMongo bandeja;
    @Autowired
    MongoTemplate mongo;

    @BeforeEach
    void limpiar() {
        mongo.remove(new Query(), BandejaSalidaMongo.COLECCION); // el directorio de Mongo del test persiste entre corridas
    }

    private final Instant ahora = Instant.parse("2026-12-09T12:00:00Z");

    @Test
    void devuelveLosPendientesEnOrdenYOlvidaLosEnviados() {
        MensajeSaliente primero = MensajeSaliente.nuevo("JMS:ruta.iniciada", "cola", "{}", ahora);
        MensajeSaliente segundo = MensajeSaliente.nuevo("JMS:entrega.realizada", "cola", "{}", ahora);
        bandeja.guardar(primero);
        bandeja.guardar(segundo);

        assertThat(bandeja.pendientes(10)).extracting(MensajeSaliente::tipo)
                .containsExactly("JMS:ruta.iniciada", "JMS:entrega.realizada");

        primero.marcarEnviado(ahora);
        bandeja.guardar(primero);

        assertThat(bandeja.pendientes(10)).extracting(MensajeSaliente::tipo).containsExactly("JMS:entrega.realizada");
    }
}
