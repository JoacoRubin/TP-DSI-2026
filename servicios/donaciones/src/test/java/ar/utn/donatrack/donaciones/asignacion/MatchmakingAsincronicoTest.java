package ar.utn.donatrack.donaciones.asignacion;

import ar.utn.donatrack.donaciones.asignacion.application.EjecutarMatchmaking;
import ar.utn.donatrack.donaciones.compartido.application.Notificador;
import ar.utn.donatrack.donaciones.compartido.application.PublicadorEventos;
import ar.utn.donatrack.donaciones.compartido.application.ServicioCuentas;
import ar.utn.donatrack.donaciones.compartido.application.ServicioLogistica;
import ar.utn.donatrack.donaciones.compartido.infrastructure.TareasProgramadas;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.config.CronTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Entrega 2, req. 3: "garantizar la ejecución asincrónica de los algoritmos de asignación".
 * <p>
 * Contexto Spring real (con {@code @EnableAsync} y {@code @EnableScheduling}); sólo se reemplaza el caso
 * de uso por uno que tarda lo que haga falta, para demostrar que la request no lo espera.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability(tracing = false)
@ActiveProfiles("test")
class MatchmakingAsincronicoTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    List<ScheduledTaskHolder> programadas;

    @MockitoBean
    EjecutarMatchmaking matchmaking;
    @MockitoBean
    ServicioCuentas cuentas;
    @MockitoBean
    ServicioLogistica logistica;
    @MockitoBean
    Notificador notificador;
    @MockitoBean
    PublicadorEventos eventos;

    /** Mantiene "ocupado" al algoritmo hasta que el test lo libera. */
    private final CountDownLatch liberar = new CountDownLatch(1);

    @AfterEach
    void soltarElAlgoritmo() {
        liberar.countDown(); // nunca dejar un hilo del executor colgado entre tests
    }

    private static RequestPostProcessor conRol(String rol) {
        return jwt().jwt(j -> j.claim("rol", rol).claim("email", "alguien@donatrack.org"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @Test
    void laEjecucionADemandaResponde202SinEsperarAQueTerminenLosAlgoritmos() throws Exception {
        AtomicReference<String> hiloDelAlgoritmo = new AtomicReference<>();
        CountDownLatch empezo = new CountDownLatch(1);
        when(matchmaking.ejecutar()).thenAnswer(inv -> {
            hiloDelAlgoritmo.set(Thread.currentThread().getName());
            empezo.countDown();
            liberar.await(30, TimeUnit.SECONDS); // una evaluación larga
            return 12;
        });
        String hiloDeLaRequest = Thread.currentThread().getName();

        long inicio = System.nanoTime();
        mvc.perform(post("/api/matchmaking/ejecuciones").with(conRol("ADMIN")))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.estado").value("EN_CURSO"));
        long demoraMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio);

        assertThat(empezo.await(5, TimeUnit.SECONDS)).as("el algoritmo arrancó en segundo plano").isTrue();
        assertThat(liberar.getCount()).as("respondió mientras el algoritmo seguía corriendo").isEqualTo(1);
        assertThat(demoraMs).as("la request no esperó al algoritmo").isLessThan(5_000);
        assertThat(hiloDelAlgoritmo.get()).as("corre en otro hilo (executor de @Async)").isNotEqualTo(hiloDeLaRequest);

        liberar.countDown();
        verify(matchmaking, timeout(5_000).times(1)).ejecutar();
    }

    @Test
    void soloLaAdministracionPuedeDispararLosAlgoritmos() throws Exception {
        mvc.perform(post("/api/matchmaking/ejecuciones").with(conRol("DONANTE"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/matchmaking/ejecuciones")).andExpect(status().isUnauthorized());

        verify(matchmaking, never()).ejecutar();
    }

    @Test
    void laEjecucionNocturnaQuedaProgramadaALas3EnHoraArgentina() throws Exception {
        Scheduled cron = TareasProgramadas.class.getMethod("matchmakingNocturno").getAnnotation(Scheduled.class);
        assertThat(cron.zone()).isEqualTo("America/Argentina/Buenos_Aires");

        List<CronTask> nocturnas = programadas.stream()
                .flatMap(h -> h.getScheduledTasks().stream())
                .map(ScheduledTask::getTask)
                .filter(CronTask.class::isInstance).map(CronTask.class::cast)
                // Spring 6.2 envuelve el ScheduledMethodRunnable (seguimiento de resultados); su toString
                // sigue siendo el del método programado.
                .filter(t -> t.getRunnable().toString().endsWith("TareasProgramadas.matchmakingNocturno"))
                .toList();

        assertThat(nocturnas).singleElement().satisfies(t -> {
            assertThat(t.getExpression()).isEqualTo("0 0 3 * * *");
            assertThat(t.toString()).contains("matchmakingNocturno");
        });
    }
}
