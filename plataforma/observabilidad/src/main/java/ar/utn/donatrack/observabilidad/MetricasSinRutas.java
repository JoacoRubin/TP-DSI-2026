package ar.utn.donatrack.observabilidad;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * /actuator/prometheus es público para que Prometheus lo consulte sin credenciales, así que lo que
 * publica no puede revelar el equipo: las métricas de disco ({@code disk.free}, {@code disk.total})
 * llevaban la ruta absoluta del proyecto, con el usuario de Windows. El espacio libre sigue medido.
 */
@AutoConfiguration
public class MetricasSinRutas {

    private static final MeterFilter SIN_PATH = MeterFilter.ignoreTags("path");

    @Bean
    MeterFilter sinRutasDeDisco() {
        return new MeterFilter() {
            @Override
            public Meter.Id map(Meter.Id id) {
                return id.getName().startsWith("disk.") ? SIN_PATH.map(id) : id;
            }
        };
    }
}
