package ar.utn.donatrack.logistica.configuracion;

import ar.utn.donatrack.contratos.demo.DatosDemo.DonacionDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.DonanteDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EntidadDemo;
import ar.utn.donatrack.logistica.compartido.infrastructure.AlmacenFotos;
import ar.utn.donatrack.logistica.entregas.domain.DetalleDonacion;
import ar.utn.donatrack.logistica.entregas.domain.Destino;
import ar.utn.donatrack.logistica.entregas.domain.Entrega;
import ar.utn.donatrack.logistica.entregas.domain.EntregaRepositorio;
import ar.utn.donatrack.logistica.entregas.domain.EstadoEntrega;
import ar.utn.donatrack.logistica.entregas.domain.RegistroEstado;
import ar.utn.donatrack.logistica.flota.domain.Camion;
import ar.utn.donatrack.logistica.flota.domain.CamionRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static ar.utn.donatrack.contratos.demo.DatosDemo.*;

/** Flota demo + entregas históricas (coinciden con las donaciones históricas de Donaciones). */
@Component
@Profile("local")
class SembradorDatosDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SembradorDatosDemo.class);
    private final CamionRepositorio camiones;
    private final EntregaRepositorio entregas;
    private final AlmacenFotos fotos;
    private final Clock reloj;

    SembradorDatosDemo(CamionRepositorio camiones, EntregaRepositorio entregas, AlmacenFotos fotos, Clock reloj) {
        this.camiones = camiones;
        this.entregas = entregas;
        this.fotos = fotos;
        this.reloj = reloj;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (camiones.buscar(CAMION_1).isPresent()) {
            return;
        }
        camiones.guardar(Camion.registrar(CAMION_1, CAMION_1_PATENTE, 18, 3.2, 3500, depositoDelCamion(CAMION_1)));
        camiones.guardar(Camion.registrar(CAMION_2, CAMION_2_PATENTE, 30, 3.8, 7000, depositoDelCamion(CAMION_2)));

        // Una entrega por cada donación entregada de la historia compartida (mismos ids que Donaciones).
        List<DonacionDemo> entregadas = HISTORIA.stream().filter(DonacionDemo::entregada).toList();
        for (int i = 0; i < entregadas.size(); i++) {
            DonacionDemo d = entregadas.get(i);
            String foto = fotos.guardarFotoDemo("demo-" + d.id(), d.subcategoria(), COLORES[i % COLORES.length]);
            entregas.guardar(historica(d, foto));
        }
        log.info("Datos demo de logística: 2 camiones y {} entregas históricas", entregadas.size());
    }

    private static final String[] COLORES = {"#0b4a8b", "#083766", "#1c2430", "#3d5a80"}; // paleta de la app: azul cartel y grafito

    private static final Map<UUID, Destino> DESTINOS = ENTIDADES.stream().collect(Collectors.toMap(EntidadDemo::id,
            e -> new Destino(e.razonSocial(), e.direccion(), e.latitud(), e.longitud())));

    private static final Map<UUID, String> NOMBRES_DONANTES = DONANTES.stream()
            .collect(Collectors.toMap(DonanteDemo::id, DonanteDemo::nombreCompleto));

    private Entrega historica(DonacionDemo d, String foto) {
        Instant entregada = d.entregadaEn(reloj);
        return new Entrega(UUID.nameUUIDFromBytes(("entrega-" + d.id()).getBytes()), d.id(), d.donanteId(),
                NOMBRES_DONANTES.get(d.donanteId()), d.entregadaA(), DESTINOS.get(d.entregadaA()), d.deposito(),
                new DetalleDonacion(d.titulo(), d.subcategoria(), d.cantidad(), d.unidad()),
                20, 0.4, EstadoEntrega.ENTREGADA, null, d.camion(), d.patente(),
                List.of(foto), null, entregada, entregada.minus(Duration.ofDays(2)),
                List.of(new RegistroEstado(EstadoEntrega.ENTREGADA, entregada, "Recepción confirmada")));
    }
}
