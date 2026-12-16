package ar.utn.donatrack.notificaciones.configuracion;

import ar.utn.donatrack.notificaciones.envios.domain.Notificacion;
import ar.utn.donatrack.notificaciones.envios.domain.NotificacionRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * Bandejas con historia para la demo: sin esto, la solapa Notificaciones arrancaba vacía hasta que pasara algo.
 * Sólo con la base vacía (como los demás sembradores) y en el perfil local.
 */
@Component
@Profile("local")
class SembradorNotificacionesDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SembradorNotificacionesDemo.class);
    private final NotificacionRepositorio repositorio;
    private final Clock reloj;

    SembradorNotificacionesDemo(NotificacionRepositorio repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Notificacion> demo = NotificacionesDemo.generar(reloj);
        if (repositorio.buscar(demo.get(0).id()).isPresent()) {
            return;
        }
        demo.forEach(repositorio::guardar);
        log.info("Notificaciones demo sembradas: {}", demo.size());
    }
}
