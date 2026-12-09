package ar.utn.donatrack.donaciones.donantes.infrastructure.persistencia;

import ar.utn.donatrack.contratos.notificaciones.MedioNotificacion;
import ar.utn.donatrack.donaciones.Fixtures;
import ar.utn.donatrack.donaciones.beneficiarias.domain.EntidadRepositorio;
import ar.utn.donatrack.donaciones.donantes.domain.Documento;
import ar.utn.donatrack.donaciones.donantes.domain.DonanteRepositorio;
import ar.utn.donatrack.donaciones.donantes.domain.Genero;
import ar.utn.donatrack.donaciones.donantes.domain.MediosContacto;
import ar.utn.donatrack.donaciones.donantes.domain.PersonaHumana;
import ar.utn.donatrack.donaciones.donantes.domain.TipoDocumento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static ar.utn.donatrack.donaciones.Fixtures.AHORA;
import static ar.utn.donatrack.donaciones.Fixtures.direccion;
import static org.assertj.core.api.Assertions.assertThat;

/** Auditoría B-12: buscar "%" o "_" devolvía todos los donantes y entidades (comodines de LIKE sin escapar). */
@DataJpaTest(includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
        classes = {DonanteRepositorio.class, EntidadRepositorio.class}))
@ActiveProfiles("test")
class BusquedaSinComodinesJpaTest {

    @Autowired
    DonanteRepositorio donantes;
    @Autowired
    EntidadRepositorio entidades;

    @BeforeEach
    void preparar() {
        donantes.guardar(PersonaHumana.registrar(UUID.randomUUID(), "Ana", "Pérez", 30, new Documento(TipoDocumento.DNI, "12345678"),
                Genero.FEMENINO, direccion(), new MediosContacto("ana@mail.com", null, null, MedioNotificacion.EMAIL), AHORA));
        donantes.guardar(PersonaHumana.registrar(UUID.randomUUID(), "Ciento", "Por_Ciento 100%", 40, new Documento(TipoDocumento.DNI, "23456789"),
                Genero.MASCULINO, direccion(), new MediosContacto("cien@mail.com", null, null, MedioNotificacion.EMAIL), AHORA));
        entidades.guardar(Fixtures.entidad("Comedor Los Pibes"));
    }

    @Test
    void losComodinesSeBuscanComoTextoLiteral() {
        assertThat(donantes.listar("_", 0, 10).total()).isEqualTo(1);   // sólo el que tiene "_" en el nombre
        assertThat(donantes.listar("100%", 0, 10).total()).isEqualTo(1);
        assertThat(donantes.listar("a%a", 0, 10).total()).isZero();
        assertThat(entidades.listarActivas("%")).isEmpty();
        assertThat(entidades.listarActivas("_")).isEmpty();
        assertThat(entidades.listarActivas("pibes")).hasSize(1);
    }
}
