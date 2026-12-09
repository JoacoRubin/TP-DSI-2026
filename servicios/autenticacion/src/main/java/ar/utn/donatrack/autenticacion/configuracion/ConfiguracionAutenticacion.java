package ar.utn.donatrack.autenticacion.configuracion;

import ar.utn.donatrack.soporte.seguridad.ErroresDeSeguridad;
import ar.utn.donatrack.autenticacion.usuarios.application.ActivarCuenta;
import ar.utn.donatrack.autenticacion.usuarios.application.DarDeBajaCuentas;
import ar.utn.donatrack.autenticacion.usuarios.application.EmisorTokens;
import ar.utn.donatrack.autenticacion.usuarios.application.EmitirTokenServicio;
import ar.utn.donatrack.autenticacion.usuarios.application.GeneradorSecretos;
import ar.utn.donatrack.autenticacion.usuarios.application.HasheadorClaves;
import ar.utn.donatrack.autenticacion.usuarios.application.IniciarSesion;
import ar.utn.donatrack.autenticacion.usuarios.application.IniciarSesionSocial;
import ar.utn.donatrack.autenticacion.usuarios.application.RegistrarUsuario;
import ar.utn.donatrack.autenticacion.usuarios.application.RegistrarUsuariosEnLote;
import ar.utn.donatrack.autenticacion.usuarios.domain.UsuarioRepositorio;
import ar.utn.donatrack.autenticacion.usuarios.infrastructure.seguridad.ClavesRsa;
import ar.utn.donatrack.autenticacion.usuarios.infrastructure.seguridad.JwtEmisorTokens;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.nio.file.Path;
import java.time.Clock;

/**
 * Composition root: acá (y sólo acá) se cablean casos de uso con sus adaptadores.
 * Los casos de uso son POJOs: no tienen anotaciones de Spring.
 */
@Configuration
public class ConfiguracionAutenticacion {

    @Bean
    ClavesRsa clavesRsa(PropiedadesAutenticacion props) {
        return ClavesRsa.cargarOGenerar(Path.of(props.directorioClaves()));
    }

    @Bean
    JwtEncoder jwtEncoder(ClavesRsa claves) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(claves.jwk())));
    }

    @Bean
    JwtDecoder jwtDecoder(ClavesRsa claves) {
        return NimbusJwtDecoder.withPublicKey(claves.publica()).build();
    }

    @Bean
    EmisorTokens emisorTokens(JwtEncoder encoder, ClavesRsa claves, Clock reloj, PropiedadesAutenticacion props) {
        return new JwtEmisorTokens(encoder, claves.jwk().getKeyID(), reloj, props.vigenciaTokenUsuario(),
                props.vigenciaTokenServicio());
    }

    @Bean
    IniciarSesion iniciarSesion(UsuarioRepositorio r, HasheadorClaves h, EmisorTokens e) {
        return new IniciarSesion(r, h, e);
    }

    @Bean
    IniciarSesionSocial iniciarSesionSocial(UsuarioRepositorio r, EmisorTokens e) {
        return new IniciarSesionSocial(r, e);
    }

    @Bean
    RegistrarUsuario registrarUsuario(UsuarioRepositorio r, HasheadorClaves h, GeneradorSecretos s, Clock reloj) {
        return new RegistrarUsuario(r, h, s, reloj);
    }

    @Bean
    RegistrarUsuariosEnLote registrarUsuariosEnLote(UsuarioRepositorio r, GeneradorSecretos s, Clock reloj) {
        return new RegistrarUsuariosEnLote(r, s, reloj);
    }

    @Bean
    DarDeBajaCuentas darDeBajaCuentas(UsuarioRepositorio r) {
        return new DarDeBajaCuentas(r);
    }

    @Bean
    ActivarCuenta activarCuenta(UsuarioRepositorio r, HasheadorClaves h, Clock reloj) {
        return new ActivarCuenta(r, h, reloj);
    }

    @Bean
    EmitirTokenServicio emitirTokenServicio(PropiedadesAutenticacion props, EmisorTokens e) {
        return new EmitirTokenServicio(props.clientesServicio(), e);
    }

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, JwtAuthenticationConverter conversor) throws Exception {
        return http
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        // Entrega una sesión a partir de un email: sólo con token de servicio (y el caso de uso
                        // exige además que sea el del front). Va ANTES del permitAll de /api/auth/**.
                        .requestMatchers(HttpMethod.POST, "/api/auth/social").hasRole("SERVICIO")
                        .requestMatchers("/api/auth/**", "/.well-known/**", "/actuator/health/**", "/actuator/prometheus",
                                "/error", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/usuarios/**").hasAnyRole("SERVICIO", "ADMIN")
                        .anyRequest().authenticated())
                // Los 401/403 de la cadena, como Problem Details (antes salían sin cuerpo)
                .exceptionHandling(e -> e.authenticationEntryPoint(ErroresDeSeguridad.NO_AUTENTICADO)
                        .accessDeniedHandler(ErroresDeSeguridad.SIN_PERMISO))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(conversor))
                        .authenticationEntryPoint(ErroresDeSeguridad.NO_AUTENTICADO)
                        .accessDeniedHandler(ErroresDeSeguridad.SIN_PERMISO))
                .build();
    }
}
