package ar.utn.donatrack.donaciones.donaciones.infrastructure.persistencia;

import ar.utn.donatrack.donaciones.Fixtures;
import ar.utn.donatrack.donaciones.donaciones.domain.Donacion;
import ar.utn.donatrack.donaciones.donaciones.domain.DonacionRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auditoría H12: dos asignaciones simultáneas de la misma donación leían EN_DEPOSITO y las dos avanzaban; lo
 * que frenaba a la segunda era, de casualidad, la clave primaria del historial (409 "dato demasiado largo o ya
 * registrado"). La lectura para modificar bloquea la fila: la segunda espera, lee ASIGNADA y recibe el 422 de siempre.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(RepositorioDonacionesJpa.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AsignacionConcurrenteJpaTest {

    @Autowired
    DonacionRepositorio donaciones;
    @Autowired
    PlatformTransactionManager tm;

    @Test
    void unaSegundaLecturaParaModificarEsperaAQueTermineLaPrimera() throws Exception {
        TransactionTemplate tx = new TransactionTemplate(tm);
        Donacion d = Fixtures.donacion(Fixtures.SILLAS, "Sillas", 4);
        tx.executeWithoutResult(s -> donaciones.guardar(d));
        CountDownLatch primeraBloqueo = new CountDownLatch(1);

        CompletableFuture<Long> primera = CompletableFuture.supplyAsync(() -> tx.execute(s -> {
            donaciones.buscarParaModificar(d.id()).orElseThrow();
            primeraBloqueo.countDown();
            dormir(400);
            return System.nanoTime(); // instante del commit (aprox.)
        }));
        primeraBloqueo.await(5, TimeUnit.SECONDS);
        CompletableFuture<Long> segunda = CompletableFuture.supplyAsync(() -> tx.execute(s -> {
            donaciones.buscarParaModificar(d.id()).orElseThrow();
            return System.nanoTime();
        }));

        assertThat(segunda.get(5, TimeUnit.SECONDS)).as("la segunda lee recién cuando la primera terminó")
                .isGreaterThanOrEqualTo(primera.get(5, TimeUnit.SECONDS));
    }

    private static void dormir(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
