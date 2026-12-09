package ar.utn.donatrack.observabilidad;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.binder.jvm.DiskSpaceMetrics;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.io.File;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Auditoría (B-16): /actuator/prometheus es público para que Prometheus lo consulte, y las métricas
 * de disco publicaban la ruta absoluta del proyecto, con el usuario de Windows incluido.
 */
class MetricasSinRutasTest {

    @Test
    void lasMetricasDeDiscoNoPublicanLaRutaDelProyecto() {
        SimpleMeterRegistry registro = new SimpleMeterRegistry();
        registro.config().meterFilter(new MetricasSinRutas().sinRutasDeDisco());
        new DiskSpaceMetrics(new File(".")).bindTo(registro);

        assertThat(registro.getMeters()).isNotEmpty().allSatisfy((Meter m) ->
                assertThat(m.getId().getTag("path")).as(m.getId().getName()).isNull());
        assertThat(registro.find("disk.free").gauge()).as("la métrica sigue estando").isNotNull();
    }

    @Test
    void lasDemasEtiquetasLlamadasPathNoSeTocan() {
        SimpleMeterRegistry registro = new SimpleMeterRegistry();
        registro.config().meterFilter(new MetricasSinRutas().sinRutasDeDisco());
        registro.counter("otra.metrica", "path", "/api").increment();

        assertThat(registro.find("otra.metrica").counter().getId().getTag("path")).isEqualTo("/api");
    }

    @Test
    void seRegistraComoFiltroDeMetricas() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(MetricasSinRutas.class))
                .run(ctx -> assertThat(ctx).hasSingleBean(MeterFilter.class));
    }
}
