package ar.utn.donatrack.logistica.compartido.infrastructure.persistencia;

import ar.utn.donatrack.logistica.entregas.domain.DetalleDonacion;
import ar.utn.donatrack.logistica.entregas.domain.Destino;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;
import ar.utn.donatrack.logistica.flota.domain.Camion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auditoría H11: dos confirmaciones simultáneas de la misma recepción leían la entrega EN_TRASLADO, las dos
 * pasaban la validación en memoria y las dos se guardaban (dos EntregaRealizada, una foto huérfana). El guardado
 * es condicional: sólo se aplica si la entrega sigue en el estado en que se leyó.
 */
@DataMongoTest(properties = "de.flapdoodle.mongodb.embedded.database-dir=target/mongo-test-recepcion") // otro contexto => otro mongod
@Import(RepositorioEntregasMongo.class)
class RecepcionConcurrenteMongoTest {

    @Autowired
    RepositorioEntregasMongo entregas;

    private final Instant ahora = Instant.parse("2026-12-09T12:00:00Z");

    @Test
    void deDosConfirmacionesSimultaneasSoloSeGuardaLaPrimera() {
        Entrega e = Entrega.nueva(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Ana", UUID.randomUUID(),
                new Destino("Escuela", "x", -35, -58), new DetalleDonacion("Sillas", "Sillas", 1, "u"), 1, 1, ahora);
        e.enviarAPlanificar(ahora);
        e.planificar(UUID.randomUUID(), Camion.registrar(UUID.randomUUID(), "AE123BC", 20, 3, 3500), ahora);
        e.iniciarTraslado(ahora);
        entregas.guardar(e);
        Entrega lecturaA = entregas.buscar(e.id()).orElseThrow();
        Entrega lecturaB = entregas.buscar(e.id()).orElseThrow();
        lecturaA.confirmarRecepcion(List.of("/api/fotos/a.jpg"), ahora);
        lecturaB.confirmarRecepcion(List.of("/api/fotos/b.jpg"), ahora);

        assertThat(entregas.guardarSiSigueEn(lecturaA, EstadoEntrega.EN_TRASLADO)).isTrue();
        assertThat(entregas.guardarSiSigueEn(lecturaB, EstadoEntrega.EN_TRASLADO)).isFalse();

        assertThat(entregas.buscar(e.id()).orElseThrow().fotos()).containsExactly("/api/fotos/a.jpg");
    }
}
