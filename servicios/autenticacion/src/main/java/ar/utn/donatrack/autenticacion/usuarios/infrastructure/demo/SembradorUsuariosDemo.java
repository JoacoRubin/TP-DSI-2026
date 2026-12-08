package ar.utn.donatrack.autenticacion.usuarios.infrastructure.demo;

import ar.utn.donatrack.autenticacion.usuarios.application.NuevoUsuario;
import ar.utn.donatrack.autenticacion.usuarios.application.RegistrarUsuario;
import ar.utn.donatrack.autenticacion.usuarios.domain.Rol;
import ar.utn.donatrack.autenticacion.usuarios.domain.UsuarioRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static ar.utn.donatrack.contratos.demo.DatosDemo.*;

/** Cuentas de demostración (sólo perfil local). Idempotente: no duplica si ya existen. */
@Component
@Profile("local")
class SembradorUsuariosDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SembradorUsuariosDemo.class);
    private final RegistrarUsuario registrar;
    private final UsuarioRepositorio usuarios;

    SembradorUsuariosDemo(RegistrarUsuario registrar, UsuarioRepositorio usuarios) {
        this.registrar = registrar;
        this.usuarios = usuarios;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<NuevoUsuario> demo = new ArrayList<>(List.of(
                new NuevoUsuario(ADMIN_EMAIL, "Administración DonaTrack", Rol.ADMIN, null, ADMIN.toString(), CLAVE_DEMO)));
        CHOFERES.forEach(c -> demo.add(new NuevoUsuario(c.email(), c.nombre(), Rol.CHOFER, null, c.patente(),
                CLAVE_DEMO)));
        DONANTES.forEach(d -> demo.add(new NuevoUsuario(d.email(), d.nombreCompleto(), Rol.DONANTE,
                d.humana() ? "HUMANA" : "JURIDICA", d.id().toString(), CLAVE_DEMO)));
        ENTIDADES.forEach(e -> demo.add(new NuevoUsuario(e.email(), e.razonSocial(), Rol.BENEFICIARIA, null,
                e.id().toString(), CLAVE_DEMO)));
        int creados = 0;
        for (NuevoUsuario u : demo) {
            if (!usuarios.existeEmail(u.email())) {
                registrar.ejecutar(u);
                creados++;
            }
        }
        log.info("Usuarios demo: {} creados (clave para todos: {})", creados, CLAVE_DEMO);
    }
}
