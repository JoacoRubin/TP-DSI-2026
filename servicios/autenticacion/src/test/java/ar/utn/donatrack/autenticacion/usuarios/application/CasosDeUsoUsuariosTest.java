package ar.utn.donatrack.autenticacion.usuarios.application;

import ar.utn.donatrack.autenticacion.usuarios.domain.EstadoUsuario;
import ar.utn.donatrack.autenticacion.usuarios.domain.Rol;
import ar.utn.donatrack.autenticacion.usuarios.domain.Usuario;
import ar.utn.donatrack.autenticacion.usuarios.domain.UsuarioRepositorio;
import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CasosDeUsoUsuariosTest {

    private final Clock reloj = Clock.fixed(Instant.parse("2026-11-16T12:00:00Z"), ZoneOffset.UTC);
    private RepositorioEnMemoria repositorio;
    private final HasheadorClaves hasheador = new HasheadorClaves() {
        public String hashear(String clave) { return "H(" + clave + ")"; }
        public boolean coincide(String clave, String hash) { return hash.equals("H(" + clave + ")"); }
    };
    private final AtomicInteger secuencia = new AtomicInteger();
    private final GeneradorSecretos secretos = () -> "secreto-" + secuencia.incrementAndGet();
    private final EmisorTokens emisor = new EmisorTokens() {
        public TokenEmitido paraUsuario(Usuario u) { return new TokenEmitido("jwt-" + u.email(), 3600); }
        public TokenEmitido paraServicio(String clientId) { return new TokenEmitido("jwt-" + clientId, 600); }
    };

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioEnMemoria();
    }

    private NuevoUsuario nuevo(String email, String clave) {
        return new NuevoUsuario(email, "Nombre", Rol.DONANTE, "HUMANA", UUID.randomUUID().toString(), clave);
    }

    @Test
    void registrarConClaveCreaUnUsuarioActivoQuePuedeIniciarSesion() {
        new RegistrarUsuario(repositorio, hasheador, secretos, reloj).ejecutar(nuevo("ana@mail.com", "Donar2026"));

        TokenEmitido token = new IniciarSesion(repositorio, hasheador, emisor).ejecutar("ana@mail.com", "Donar2026").token();

        assertThat(token.accessToken()).isEqualTo("jwt-ana@mail.com");
    }

    @Test
    void registrarSinClaveDevuelveTokenDeActivacionYLaCuentaQuedaPendiente() {
        ResultadoAlta alta = new RegistrarUsuario(repositorio, hasheador, secretos, reloj).ejecutar(nuevo("ana@mail.com", null));

        assertThat(alta.tokenActivacion()).isEqualTo("secreto-1");
        assertThat(repositorio.buscarPorEmail("ana@mail.com")).get()
                .extracting(Usuario::estado).isEqualTo(EstadoUsuario.PENDIENTE_ACTIVACION);
    }

    @Test
    void activarCuentaPermiteIngresarConLaNuevaClave() {
        ResultadoAlta alta = new RegistrarUsuario(repositorio, hasheador, secretos, reloj).ejecutar(nuevo("ana@mail.com", null));

        new ActivarCuenta(repositorio, hasheador, reloj).ejecutar(alta.tokenActivacion(), "Nueva2026");

        assertThat(new IniciarSesion(repositorio, hasheador, emisor).ejecutar("ana@mail.com", "Nueva2026")).isNotNull();
    }

    @Test
    void credencialesInvalidasNoRevelanSiElEmailExiste() {
        new RegistrarUsuario(repositorio, hasheador, secretos, reloj).ejecutar(nuevo("ana@mail.com", "Donar2026"));
        IniciarSesion login = new IniciarSesion(repositorio, hasheador, emisor);

        assertThatThrownBy(() -> login.ejecutar("ana@mail.com", "mala1234")).isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("Email o contraseña incorrectos");
        assertThatThrownBy(() -> login.ejecutar("nadie@mail.com", "mala1234")).isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("Email o contraseña incorrectos");
    }

    @Test
    void noSePermitenEmailsDuplicados() {
        RegistrarUsuario registrar = new RegistrarUsuario(repositorio, hasheador, secretos, reloj);
        registrar.ejecutar(nuevo("ana@mail.com", "Donar2026"));
        assertThatThrownBy(() -> registrar.ejecutar(nuevo("ANA@mail.com", "Donar2026")))
                .isInstanceOf(ar.utn.donatrack.contratos.errores.ConflictoException.class); // 409 (auditoría M-04)
    }

    @Test
    void elLoteCreaLosNuevosYActualizaLosExistentesSinRegenerarCredenciales() {
        new RegistrarUsuario(repositorio, hasheador, secretos, reloj).ejecutar(nuevo("ana@mail.com", "Donar2026"));

        List<ResultadoAlta> resultados = new RegistrarUsuariosEnLote(repositorio, secretos, reloj).ejecutar(List.of(
                new NuevoUsuario("ana@mail.com", "Ana Actualizada", Rol.DONANTE, "HUMANA", "r1", null),
                new NuevoUsuario("beto@mail.com", "Beto", Rol.DONANTE, "HUMANA", "r2", null)));

        assertThat(resultados).extracting(ResultadoAlta::email, ResultadoAlta::creado)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("ana@mail.com", false),
                        org.assertj.core.groups.Tuple.tuple("beto@mail.com", true));
        assertThat(resultados.get(0).tokenActivacion()).isNull();
        assertThat(resultados.get(1).tokenActivacion()).isNotBlank();
        assertThat(repositorio.buscarPorEmail("ana@mail.com")).get().extracting(Usuario::nombre).isEqualTo("Ana Actualizada");
    }

    // Pruebas exploratorias: un donante o una entidad dados de baja seguían pudiendo iniciar sesión.

    private void conCuenta(String email, Rol rol, String referencia) {
        new RegistrarUsuario(repositorio, hasheador, secretos, reloj)
                .ejecutar(new NuevoUsuario(email, "Nombre", rol, null, referencia, "Donar2026"));
    }

    // ---- Login social (bonus): el front ya verificó la identidad con Google y canjea el email verificado.

    @Test
    void elFrontCanjeaUnEmailVerificadoPorLaSesionDeLaCuentaExistente() {
        conCuenta("ana@mail.com", Rol.DONANTE, "donante-1");

        Sesion s = new IniciarSesionSocial(repositorio, emisor).ejecutar("  ANA@mail.com ", "servicio:front");

        assertThat(s.token().accessToken()).isEqualTo("jwt-ana@mail.com");
        assertThat(s.referencia()).isEqualTo("donante-1");
    }

    @Test
    void ningunOtroServicioPuedeCanjearUnEmailPorUnaSesion() {
        conCuenta("ana@mail.com", Rol.DONANTE, "donante-1");

        assertThatThrownBy(() -> new IniciarSesionSocial(repositorio, emisor).ejecutar("ana@mail.com", "servicio:donaciones"))
                .isInstanceOf(ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException.class);
        assertThatThrownBy(() -> new IniciarSesionSocial(repositorio, emisor).ejecutar("ana@mail.com", null))
                .isInstanceOf(ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException.class);
    }

    @Test
    void unEmailSinCuentaNoCreaNadaYPideRegistrarse() {
        assertThatThrownBy(() -> new IniciarSesionSocial(repositorio, emisor).ejecutar("nadie@mail.com", "servicio:front"))
                .isInstanceOf(ReglaDeNegocioException.class).hasMessageContaining("registrate");
        assertThat(repositorio.existeEmail("nadie@mail.com")).isFalse();
    }

    @Test
    void unaCuentaDadaDeBajaTampocoIngresaConGoogle() {
        conCuenta("comedor@mail.com", Rol.BENEFICIARIA, "entidad-1");
        new DarDeBajaCuentas(repositorio).ejecutar("entidad-1", Set.of("ROLE_SERVICIO"));

        assertThatThrownBy(() -> new IniciarSesionSocial(repositorio, emisor).ejecutar("comedor@mail.com", "servicio:front"))
                .hasMessageContaining("baja");
    }

    @Test
    void laBajaImpideIngresarConTodasLasCuentasDeEsaReferencia() {
        conCuenta("comedor@mail.com", Rol.BENEFICIARIA, "entidad-1");
        conCuenta("direccion@mail.com", Rol.BENEFICIARIA, "entidad-1"); // una entidad puede tener varios emails
        conCuenta("otra@mail.com", Rol.BENEFICIARIA, "entidad-2");

        int bajas = new DarDeBajaCuentas(repositorio).ejecutar("entidad-1", Set.of("ROLE_SERVICIO"));

        assertThat(bajas).isEqualTo(2);
        IniciarSesion login = new IniciarSesion(repositorio, hasheador, emisor);
        for (String email : List.of("comedor@mail.com", "direccion@mail.com")) {
            assertThatThrownBy(() -> login.ejecutar(email, "Donar2026")).hasMessageContaining("baja");
        }
        assertThat(login.ejecutar("otra@mail.com", "Donar2026")).isNotNull();
    }

    @Test
    void unServicioNoPuedeDarDeBajaCuentasDeAdministracion() {
        conCuenta("admin@mail.com", Rol.ADMIN, "ref-admin");

        assertThatThrownBy(() -> new DarDeBajaCuentas(repositorio).ejecutar("ref-admin", Set.of("ROLE_SERVICIO")))
                .isInstanceOf(ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException.class);
        assertThat(new IniciarSesion(repositorio, hasheador, emisor).ejecutar("admin@mail.com", "Donar2026")).isNotNull();
    }

    /** En la verificación en vivo, un admin bloqueó su propia cuenta por este camino: la app quedaba sin administración. */
    @Test
    void niSiquieraUnAdminPuedeDarDeBajaCuentasDeAdministracionOChoferes() {
        conCuenta("admin@mail.com", Rol.ADMIN, "ref-admin");
        conCuenta("chofer@mail.com", Rol.CHOFER, "ref-chofer");

        for (String ref : List.of("ref-admin", "ref-chofer")) {
            assertThatThrownBy(() -> new DarDeBajaCuentas(repositorio).ejecutar(ref, Set.of("ROLE_ADMIN")))
                    .isInstanceOf(ar.utn.donatrack.contratos.errores.OperacionNoPermitidaException.class);
        }
        assertThat(new IniciarSesion(repositorio, hasheador, emisor).ejecutar("admin@mail.com", "Donar2026")).isNotNull();
    }

    @Test
    void unaReferenciaSinCuentasNoHaceNada() {
        assertThat(new DarDeBajaCuentas(repositorio).ejecutar("nadie", Set.of("ROLE_SERVICIO"))).isZero();
    }

    static class RepositorioEnMemoria implements UsuarioRepositorio {
        private final Map<String, Usuario> porEmail = new HashMap<>();

        public List<Usuario> buscarPorReferencia(String referencia) {
            return porEmail.values().stream().filter(u -> referencia.equals(u.referencia())).toList();
        }

        public Optional<Usuario> buscarPorEmail(String email) {
            return Optional.ofNullable(porEmail.get(email.trim().toLowerCase()));
        }

        public Optional<Usuario> buscarPorHashActivacion(String hash) {
            return porEmail.values().stream().filter(u -> hash.equals(u.tokenActivacionHash())).findFirst();
        }

        public List<Usuario> buscarPorEmails(Collection<String> emails) {
            return emails.stream().map(porEmail::get).filter(java.util.Objects::nonNull).toList();
        }

        public void guardar(Usuario usuario) {
            porEmail.put(usuario.email(), usuario);
        }

        public void guardarTodos(Collection<Usuario> usuarios) {
            usuarios.forEach(this::guardar);
        }

        public boolean existeEmail(String email) {
            return porEmail.containsKey(email);
        }
    }

    /** Auditoría B-17: credenciales de cliente inválidas respondían "Email o contraseña incorrectos". */
    @Test
    void unServicioConCredencialesInvalidasRecibeUnMensajeDeCliente() {
        EmitirTokenServicio servicio = new EmitirTokenServicio(java.util.Map.of("logistica", "secreto"), emisor);

        assertThatThrownBy(() -> servicio.ejecutar("x", "y")).isInstanceOf(CredencialesInvalidasException.class)
                .hasMessageContaining("clientId").hasMessageNotContaining("Email");
    }
}
