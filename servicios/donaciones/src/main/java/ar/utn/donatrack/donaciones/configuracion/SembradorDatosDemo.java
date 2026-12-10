package ar.utn.donatrack.donaciones.configuracion;

import ar.utn.donatrack.contratos.notificaciones.MedioNotificacion;
import ar.utn.donatrack.donaciones.beneficiarias.domain.EntidadBeneficiaria;
import ar.utn.donatrack.donaciones.beneficiarias.domain.EntidadRepositorio;
import ar.utn.donatrack.donaciones.beneficiarias.domain.NecesidadExtraordinaria;
import ar.utn.donatrack.donaciones.beneficiarias.domain.NecesidadRecurrente;
import ar.utn.donatrack.donaciones.beneficiarias.domain.NecesidadRepositorio;
import ar.utn.donatrack.donaciones.beneficiarias.domain.Periodicidad;
import ar.utn.donatrack.donaciones.catalogo.domain.Catalogo;
import ar.utn.donatrack.donaciones.catalogo.domain.CatalogoRepositorio;
import ar.utn.donatrack.donaciones.catalogo.domain.Categoria;
import ar.utn.donatrack.donaciones.catalogo.domain.Subcategoria;
import ar.utn.donatrack.donaciones.compartido.domain.Coordenadas;
import ar.utn.donatrack.donaciones.compartido.domain.Direccion;
import ar.utn.donatrack.contratos.demo.DatosDemo.DonacionDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.DonanteDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.EnCursoDemo;
import ar.utn.donatrack.contratos.demo.DatosDemo.Etapa;
import ar.utn.donatrack.donaciones.compartido.infrastructure.AlmacenFotos;
import ar.utn.donatrack.donaciones.donaciones.domain.Bien;
import ar.utn.donatrack.donaciones.donaciones.domain.CambioEstado;
import ar.utn.donatrack.donaciones.donaciones.domain.Donacion;
import ar.utn.donatrack.donaciones.donaciones.domain.DonacionRepositorio;
import ar.utn.donatrack.donaciones.donaciones.domain.EstadoDonacion;
import ar.utn.donatrack.donaciones.donaciones.domain.EstadoUso;
import ar.utn.donatrack.donaciones.donantes.domain.Documento;
import ar.utn.donatrack.donaciones.donantes.domain.Donante;
import ar.utn.donatrack.donaciones.donantes.domain.DonanteRepositorio;
import ar.utn.donatrack.donaciones.donantes.domain.Genero;
import ar.utn.donatrack.donaciones.donantes.domain.MediosContacto;
import ar.utn.donatrack.donaciones.donantes.domain.PersonaHumana;
import ar.utn.donatrack.donaciones.donantes.domain.PersonaJuridica;
import ar.utn.donatrack.donaciones.donantes.domain.Representante;
import ar.utn.donatrack.donaciones.donantes.domain.TipoDocumento;
import ar.utn.donatrack.donaciones.donantes.domain.TipoPersonaJuridica;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static ar.utn.donatrack.contratos.demo.DatosDemo.*;

/**
 * Datos de demostración del perfil "local". Se siembran directo por repositorio (sin pasar por
 * Autenticación): las cuentas las siembra cada servicio con los mismos IDs de {@code DatosDemo}.
 */
@Component
@Profile("local")
class SembradorDatosDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SembradorDatosDemo.class);

    private final CatalogoRepositorio catalogo;
    private final DonanteRepositorio donantes;
    private final EntidadRepositorio entidades;
    private final NecesidadRepositorio necesidades;
    private final DonacionRepositorio donaciones;
    private final AlmacenFotos fotos;
    private final Clock reloj;

    SembradorDatosDemo(CatalogoRepositorio catalogo, DonanteRepositorio donantes, EntidadRepositorio entidades,
                       NecesidadRepositorio necesidades, DonacionRepositorio donaciones, AlmacenFotos fotos, Clock reloj) {
        this.catalogo = catalogo;
        this.donantes = donantes;
        this.entidades = entidades;
        this.necesidades = necesidades;
        this.donaciones = donaciones;
        this.fotos = fotos;
        this.reloj = reloj;
    }

    /** El bien con su foto, como si se la hubieran sacado al recibirlo en el depósito. */
    private Bien bien(DonacionDemo d) {
        return new Bien(d.bien(), d.cantidad(), fotos.guardarFotoDemo("demo-bien-" + d.id(), d.subcategoria(), d.bien()));
    }

    private static Subcategoria sub(String nombre) {
        return new Subcategoria(UUID.nameUUIDFromBytes(("sub-" + nombre).getBytes()), nombre);
    }

    private static Categoria cat(String nombre, boolean perecedera, boolean estadoUso, String... subs) {
        return new Categoria(UUID.nameUUIDFromBytes(("cat-" + nombre).getBytes()), nombre, perecedera, estadoUso,
                java.util.Arrays.stream(subs).map(SembradorDatosDemo::sub).toList());
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!catalogo.estaVacio()) {
            return;
        }
        Instant ahora = reloj.instant();
        List.of(
                cat("Alimentos", true, false, "Fideos secos", "Arroz", "Legumbres secas", "Aceite vegetal", "Puré de tomate", "Leche en polvo"),
                cat("Vestimenta", false, true, "Camperas de abrigo", "Remeras", "Pantalones", "Ropa infantil", "Calzado"),
                cat("Mobiliario", false, true, "Sillas", "Mesas", "Bancos escolares", "Estanterías"),
                cat("Abrigo y descanso", false, true, "Frazadas", "Colchones", "Sábanas"),
                cat("Útiles escolares", false, false, "Cuadernos", "Lápices y lapiceras", "Mochilas"),
                cat("Higiene", true, false, "Jabón", "Pañales", "Artículos de limpieza")
        ).forEach(catalogo::guardar);
        Catalogo c = catalogo.catalogo();

        DONANTES.forEach(d -> donantes.guardar(donante(d, ahora)));
        ENTIDADES.forEach(e -> entidades.guardar(EntidadBeneficiaria.registrar(e.id(), e.razonSocial(),
                direccion(e.calle(), e.numero(), e.localidad(), e.codigoPostal(), e.latitud(), e.longitud()),
                e.telefono(), List.of(e.email()), ahora)));

        extraordinaria(ENTIDAD_ESCUELA, "Sillas", "Sillas para aula inundada", 30, "unidades", ahora);
        extraordinaria(ENTIDAD_ESCUELA, "Bancos escolares", "Bancos para reponer pérdida por inundación", 30, "unidades", ahora);
        recurrente(ENTIDAD_COMEDOR, "Fideos secos", "Paquetes de fideos secos", 100, "paquetes", Periodicidad.SEMANAL, ahora);
        recurrente(ENTIDAD_HOGAR, "Fideos secos", "Fideos para el almuerzo", 40, "paquetes", Periodicidad.SEMANAL, ahora);
        extraordinaria(ENTIDAD_HOGAR, "Frazadas", "Frazadas para el invierno", 25, "unidades", ahora);
        extraordinaria(ENTIDAD_COMEDOR, "Sillas", "Sillas para el salón comedor", 12, "unidades", ahora);
        recurrente(ENTIDAD_MERENDERO, "Leche en polvo", "Leche para la merienda", 30, "unidades", Periodicidad.SEMANAL, ahora);
        extraordinaria(ENTIDAD_MERENDERO, "Frazadas", "Frazadas para las familias del barrio", 15, "unidades", ahora);
        extraordinaria(ENTIDAD_BIBLIOTECA, "Mochilas", "Mochilas para el programa de apoyo escolar", 25, "unidades", ahora);
        extraordinaria(ENTIDAD_BIBLIOTECA, "Lápices y lapiceras", "Útiles para el taller de lectura", 40, "cajas", ahora);
        recurrente(ENTIDAD_ANCIANOS, "Pañales", "Pañales para adultos", 30, "paquetes", Periodicidad.MENSUAL, ahora);
        extraordinaria(ENTIDAD_ANCIANOS, "Colchones", "Colchones antiescaras", 6, "unidades", ahora);
        extraordinaria(ENTIDAD_ISLA_MACIEL, "Camperas de abrigo", "Abrigo para el invierno", 20, "unidades", ahora);
        recurrente(ENTIDAD_ISLA_MACIEL, "Fideos secos", "Fideos para la olla popular", 50, "paquetes", Periodicidad.SEMANAL, ahora);
        extraordinaria(ENTIDAD_BARRIO_MITRE, "Sillas", "Sillas para el salón de usos múltiples", 15, "unidades", ahora);
        recurrente(ENTIDAD_BARRIO_MITRE, "Jabón", "Jabón para el merendero", 40, "unidades", Periodicidad.MENSUAL, ahora);

        // Historia compartida con Incentivos y Logística (mismos ids): ver DatosDemo.HISTORIA.
        HISTORIA.forEach(d -> donaciones.guardar(d.entregada() ? entregada(d, c) : d.vencida() ? vencida(d, c) : enDeposito(d, c)));
        // Y las que quedan quietas en cada etapa del circuito (ver DatosDemo.EN_CURSO).
        EN_CURSO.forEach(e -> donaciones.guardar(enCurso(e, bien(e.donacion()), estadoUso(e.donacion(), c), reloj)));
        log.info("Datos demo sembrados: catálogo, {} donantes, {} entidades, necesidades y {} donaciones ({} en curso)",
                DONANTES.size(), ENTIDADES.size(), HISTORIA.size() + EN_CURSO.size(), EN_CURSO.size());
    }

    private static Direccion direccion(String calle, String numero, String localidad, String cp, double lat, double lon) {
        return new Direccion(calle, numero, localidad, "Buenos Aires", cp, new Coordenadas(lat, lon));
    }

    private static Donante donante(DonanteDemo d, Instant ahora) {
        Direccion direccion = direccion(d.calle(), d.numero(), d.localidad(), d.codigoPostal(), d.latitud(), d.longitud());
        Instant alta = ahora.minus(Duration.ofDays(d.diasDeAntiguedad()));
        if (d.humana()) {
            PersonaHumana p = PersonaHumana.registrar(d.id(), d.nombre(), d.apellido(), d.edad(),
                    new Documento(TipoDocumento.DNI, d.documento()), Genero.valueOf(d.genero()), direccion,
                    new MediosContacto(d.email(), d.telefono(), d.telefono(), MedioNotificacion.EMAIL), alta);
            p.aceptarDifusionLogros(d.difusion()); // Ana y otros consintieron la difusión (la usa n8n)
            return p;
        }
        return PersonaJuridica.registrar(d.id(), d.nombre(), TipoPersonaJuridica.valueOf(d.tipoJuridica()), d.rubro(),
                Documento.ingresado(TipoDocumento.CUIT, d.documento()), direccion,
                new MediosContacto(d.email(), d.telefono(), null, MedioNotificacion.EMAIL),
                List.of(new Representante(d.representante(), d.email())), alta);
    }

    private void extraordinaria(UUID entidad, String sub, String descripcion, int cantidad, String unidad, Instant ahora) {
        necesidades.guardar(NecesidadExtraordinaria.nueva(UUID.randomUUID(), entidad, sub(sub).id(), sub, descripcion,
                cantidad, unidad, ahora));
    }

    private void recurrente(UUID entidad, String sub, String descripcion, int cantidad, String unidad,
                            Periodicidad periodicidad, Instant ahora) {
        necesidades.guardar(NecesidadRecurrente.nueva(UUID.randomUUID(), entidad, sub(sub).id(), sub, descripcion,
                cantidad, unidad, periodicidad, ahora));
    }

    private EstadoUso estadoUso(DonacionDemo d, Catalogo c) {
        boolean exige = c.categorias().stream().filter(cat -> cat.nombre().equals(d.categoria()))
                .anyMatch(Categoria::requiereEstadoUso);
        return exige ? (d.usado() ? EstadoUso.USADO : EstadoUso.NUEVO) : null;
    }

    private LocalDate vencimiento(DonacionDemo d) {
        return d.vencimiento(reloj);
    }

    /** Perecedero que venció en el depósito sin llegar a asignarse. */
    private Donacion vencida(DonacionDemo d, Catalogo c) {
        Instant registrada = d.registradaEn(reloj);
        Instant vencio = d.vencimiento(reloj).plusDays(1).atStartOfDay(reloj.getZone()).toInstant();
        List<CambioEstado> historial = List.of(
                new CambioEstado(null, EstadoDonacion.EN_DEPOSITO, registrada, ADMIN_EMAIL, "Ingreso al depósito"),
                new CambioEstado(EstadoDonacion.EN_DEPOSITO, EstadoDonacion.VENCIDA, vencio, ADMIN_EMAIL,
                        "Venció antes de poder asignarse"));
        return new Donacion(d.id(), d.cargaId(), d.donanteId(), "Donación de " + d.categoria().toLowerCase(),
                sub(d.subcategoria()).id(), d.subcategoria(), d.categoria(), d.unidad(), vencimiento(d), estadoUso(d, c),
                List.of(bien(d)), d.cantidad() * 0.5, d.cantidad() * 0.01, d.deposito(),
                EstadoDonacion.VENCIDA, null, null, null, null, registrada, historial);
    }

    private Donacion enDeposito(DonacionDemo d, Catalogo c) {
        return Donacion.registrar(d.id(), d.cargaId(), d.donanteId(), "Donación de " + d.categoria().toLowerCase(),
                sub(d.subcategoria()).id(), d.subcategoria(), d.categoria(), d.unidad(), vencimiento(d), estadoUso(d, c),
                List.of(bien(d)), d.cantidad() * 0.5, d.cantidad() * 0.01, d.deposito(),
                ADMIN_EMAIL, d.registradaEn(reloj));
    }

    /**
     * Una donación quieta en una etapa del circuito ({@code DatosDemo.EN_CURSO}), con el historial que la
     * llevó hasta ahí: cada paso es una transición que el dominio permite.
     */
    static Donacion enCurso(EnCursoDemo e, Bien bien, EstadoUso estadoUso, Clock reloj) {
        DonacionDemo d = e.donacion();
        Instant registrada = d.registradaEn(reloj);
        Instant asignada = registrada.plus(Duration.ofHours(4));
        Instant planificada = registrada.plus(Duration.ofHours(20));
        Instant salio = reloj.instant().minus(Duration.ofMinutes(6));
        List<CambioEstado> historial = new java.util.ArrayList<>(List.of(
                new CambioEstado(null, EstadoDonacion.EN_DEPOSITO, registrada, ADMIN_EMAIL, "Ingreso al depósito"),
                new CambioEstado(EstadoDonacion.EN_DEPOSITO, EstadoDonacion.ASIGNADA, asignada, ADMIN_EMAIL, null)));
        String patente = null;
        UUID entidad = e.destino();
        switch (e.etapa()) {
            case ASIGNADA -> { }
            case PLANIFICADA -> historial.add(new CambioEstado(EstadoDonacion.ASIGNADA,
                    EstadoDonacion.LISTA_PARA_ENTREGAR, planificada, "logistica", null));
            case EN_CAMINO, NO_RECIBIDA -> {
                Instant salida = e.etapa() == Etapa.EN_CAMINO ? salio : registrada.plus(Duration.ofDays(1));
                historial.add(new CambioEstado(EstadoDonacion.ASIGNADA, EstadoDonacion.LISTA_PARA_ENTREGAR,
                        planificada.isBefore(salida) ? planificada : salida.minus(Duration.ofHours(1)), "logistica", null));
                historial.add(new CambioEstado(EstadoDonacion.LISTA_PARA_ENTREGAR, EstadoDonacion.EN_TRASLADO,
                        salida, "logistica", null));
                patente = e.patente();
                if (e.etapa() == Etapa.NO_RECIBIDA) {
                    historial.add(new CambioEstado(EstadoDonacion.EN_TRASLADO, EstadoDonacion.ENTREGA_FALLIDA,
                            salida.plus(Duration.ofHours(2)), "entidad", "La entidad estaba cerrada al llegar el camión"));
                }
            }
            case CANCELADA -> {
                historial.add(new CambioEstado(EstadoDonacion.ASIGNADA, EstadoDonacion.EN_DEPOSITO,
                        asignada.plus(Duration.ofHours(3)), ADMIN_EMAIL, "La entidad ya no necesita mesas"));
                entidad = null;
            }
        }
        return new Donacion(d.id(), d.cargaId(), d.donanteId(), "Donación de " + d.categoria().toLowerCase(),
                sub(d.subcategoria()).id(), d.subcategoria(), d.categoria(), d.unidad(), d.vencimiento(reloj), estadoUso,
                List.of(bien), d.cantidad() * 0.5, d.cantidad() * 0.01, e.deposito(),
                EstadoDonacion.valueOf(e.etapa().estadoDonacion()), null, entidad, patente, null, registrada, historial);
    }

    private Donacion entregada(DonacionDemo d, Catalogo c) {
        Instant registrada = d.registradaEn(reloj);
        Instant entregada = d.entregadaEn(reloj);
        List<CambioEstado> historial = List.of(
                new CambioEstado(null, EstadoDonacion.EN_DEPOSITO, registrada, ADMIN_EMAIL, "Ingreso al depósito"),
                new CambioEstado(EstadoDonacion.EN_DEPOSITO, EstadoDonacion.ASIGNADA, registrada.plus(Duration.ofDays(1)), ADMIN_EMAIL, null),
                new CambioEstado(EstadoDonacion.ASIGNADA, EstadoDonacion.LISTA_PARA_ENTREGAR, registrada.plus(Duration.ofDays(2)), "logistica", null),
                new CambioEstado(EstadoDonacion.LISTA_PARA_ENTREGAR, EstadoDonacion.EN_TRASLADO, entregada.minus(Duration.ofHours(3)), "logistica", null),
                new CambioEstado(EstadoDonacion.EN_TRASLADO, EstadoDonacion.ENTREGADA, entregada, "entidad", "Recepción confirmada"));
        return new Donacion(d.id(), d.cargaId(), d.donanteId(), "Donación de " + d.categoria().toLowerCase(),
                sub(d.subcategoria()).id(), d.subcategoria(), d.categoria(), d.unidad(), vencimiento(d), estadoUso(d, c),
                List.of(bien(d)), d.cantidad() * 0.5, d.cantidad() * 0.01, d.deposito(),
                EstadoDonacion.ENTREGADA, null, d.entregadaA(), d.patente(), entregada, registrada, historial);
    }
}
