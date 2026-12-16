package ar.utn.donatrack.donaciones.importacion.application;

import ar.utn.donatrack.donaciones.EnMemoria;
import ar.utn.donatrack.donaciones.compartido.application.AltaDeCuenta;
import ar.utn.donatrack.donaciones.compartido.application.Enlaces;
import ar.utn.donatrack.donaciones.donantes.domain.Donante;
import ar.utn.donatrack.donaciones.donantes.domain.PersonaHumana;
import ar.utn.donatrack.donaciones.importacion.domain.Importacion;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static ar.utn.donatrack.donaciones.Fixtures.AHORA;
import static org.assertj.core.api.Assertions.assertThat;

class ProcesarImportacionTest {

    private final Clock reloj = Clock.fixed(AHORA, ZoneOffset.UTC);
    private final EnMemoria.Importaciones importaciones = new EnMemoria.Importaciones();
    private final EnMemoria.Donantes donantes = new EnMemoria.Donantes();
    private final EnMemoria.CuentasFalsas cuentas = new EnMemoria.CuentasFalsas();
    private final EnMemoria.NotificadorFalso notificador = new EnMemoria.NotificadorFalso();

    private final EnMemoria.EventosFalsos eventos = new EnMemoria.EventosFalsos();

    private Importacion importar(List<String> lineas) {
        Importacion imp = new IniciarImportacion(importaciones, reloj).ejecutar("donantes.csv");
        return new ProcesarImportacion(importaciones, donantes, cuentas,
                new AltaDeCuenta(cuentas, notificador, new Enlaces("http://front")), eventos, EnMemoria.SIN_TRANSACCION, reloj)
                .ejecutar(imp.id(), lineas.iterator());
    }

    /** Informe de pruebas (problema 11): el nombre actualizado por CSV tiene que llegar a Incentivos. */
    @Test
    void actualizarUnDonantePorCsvLoAvisaAIncentivos() {
        importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Ana Pérez,ana@mail.com,"));
        eventos.publicados.clear();

        importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Ana Pérez Actualizada,ana@mail.com,+54 11 2222-2222"));

        assertThat(eventos.publicados).singleElement()
                .isInstanceOfSatisfying(ar.utn.donatrack.contratos.eventos.EventosDonaciones.DonanteActualizado.class, e -> {
                    assertThat(e.donante().nombre()).isEqualTo("Ana Pérez Actualizada");
                    assertThat(e.donante().telefono()).isEqualTo("+54 11 2222-2222");
                });
    }

    @Test
    void creaDonantesNuevosConCuentaPendienteYLesEnviaElEnlaceDeActivacion() {
        Importacion r = importar(List.of(
                "TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono",
                "HUMANA,DNI,12345678,Ana Pérez,ana@mail.com,+54 11 5555-5555",
                "JURIDICA,CUIT,30-12345678-1,Arcos Plateados S.A.,contacto@empresa.com,+54 11 4444-4444"));

        assertThat(r.estado()).isEqualTo(Importacion.Estado.FINALIZADA);
        assertThat(r.creados()).isEqualTo(2);
        assertThat(donantes.datos).hasSize(2);
        assertThat(notificador.deTipo("BIENVENIDA")).hasSize(2)
                .allSatisfy(n -> assertThat(n.mensaje()).contains("http://front/activar?token=tok-"));
    }

    @Test
    void siElEmailYaExisteActualizaEnLugarDeDuplicar() {
        importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Ana Pérez,ana@mail.com,"));
        Importacion r = importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Ana María Pérez,ana@mail.com,+54 11 1111-1111"));

        assertThat(r.actualizados()).isEqualTo(1);
        assertThat(r.creados()).isZero();
        assertThat(donantes.datos).hasSize(1);
        Donante ana = donantes.datos.values().iterator().next();
        assertThat(((PersonaHumana) ana).nombre()).isEqualTo("Ana María");
        assertThat(ana.contacto().telefono()).isEqualTo("+54 11 1111-1111");
        assertThat(notificador.deTipo("BIENVENIDA")).hasSize(1);
    }

    @Test
    void lasFilasInvalidasSeReportanConSuLineaYNoFrenanElProceso() {
        Importacion r = importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Ana Pérez,ana@mail.com,",
                "HUMANA,DNI,12345678,Sin Email,,",
                "HUMANA,CUIT,1,Doc Malo,doc@mail.com,",
                "JURIDICA,CUIT,30-12345678-1,Org,org@mail.com,",
                "JURIDICA,CUIT,30-12345678-9,Dígito Malo,dm@mail.com,")); // auditoría B-11: el verificador es 1

        assertThat(r.creados()).isEqualTo(2);
        assertThat(r.conError()).isEqualTo(3);
        assertThat(r.errores()).extracting(Importacion.ErrorFila::linea).containsExactlyInAnyOrder(3, 4, 6);
    }

    @Test
    void veinteMilFilasSeProcesanEnLotesSinConsultasFilaPorFila() {
        List<String> lineas = new ArrayList<>();
        lineas.add("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono");
        for (int i = 0; i < 20_000; i++) {
            lineas.add("HUMANA,DNI," + (10_000_000 + i) + ",Persona " + i + ",persona" + i + "@mail.com,");
        }

        Importacion r = importar(lineas);

        assertThat(r.creados()).isEqualTo(20_000);
        assertThat(r.filasProcesadas()).isEqualTo(20_000);
        int lotes = 20_000 / ProcesarImportacion.TAMANIO_LOTE;
        assertThat(donantes.consultasPorEmails).isEqualTo(lotes);
        assertThat(donantes.consultasPorDocumentos).isEqualTo(lotes); // el chequeo de DNI tampoco es fila por fila
        assertThat(cuentas.llamadasLote).isEqualTo(lotes);
    }

    // Informe de pruebas (problema 8): cada fila cuenta exactamente una vez y los errores son legibles.

    @Test
    void unEmailRepetidoEnElArchivoEsUnErrorDeLaSegundaFilaYLasCuentasCierran() {
        Importacion r = importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,11111111,Ana Pérez,ana@mail.com,",
                "HUMANA,DNI,22222222,Beto Ruiz,beto@mail.com,",
                "HUMANA,DNI,33333333,Ana Repetida,ana@mail.com,",
                "MARCIANA,DNI,44444444,Zorg,zorg@mail.com,",
                "HUMANA,DNI,abc,Doc Con Letras,letras@mail.com,"));

        assertThat(r.creados() + r.actualizados() + r.conError()).isEqualTo(r.filasProcesadas()).isEqualTo(5);
        assertThat(r.creados()).isEqualTo(2);
        assertThat(r.errores()).extracting(Importacion.ErrorFila::linea).containsExactlyInAnyOrder(4, 5, 6);
        assertThat(r.errores()).allSatisfy(e -> assertThat(e.mensaje()).startsWith("Línea " + e.linea() + ":"));
        assertThat(r.errores()).filteredOn(e -> e.linea() == 4).singleElement()
                .satisfies(e -> assertThat(e.mensaje()).contains("ana@mail.com").contains("línea 2"));
        assertThat(((PersonaHumana) donantes.buscarPorEmail("ana@mail.com").orElseThrow()).nombre()).isEqualTo("Ana");
    }

    /** En vivo salían 6, 7, 8, 2, 4: primero los de formato y después los de negocio. Quien corrige el archivo va de arriba abajo. */
    @Test
    void lasFilasConErrorSeListanEnElOrdenDelArchivo() {
        importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Ana Pérez,ana@mail.com,"));
        Importacion r = importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Otra Persona,otra@mail.com,",          // 2: documento de otra persona (negocio)
                "HUMANA,DNI,87654321,Beto Ruiz,beto@mail.com,",
                "HUMANA,DNI,12AB3456,Doc Con Letras,letras@mail.com,",       // 4: DNI inválido (negocio)
                "HUMANA,DNI,33333333,Email Roto,esto-no-es-un-email,",      // 5: email (formato)
                "MARCIANA,DNI,44444444,Zorg,zorg@mail.com,",                 // 6: tipo (formato)
                "HUMANA,DNI,55555555,Faltan Columnas"));                      // 7: columnas (formato)

        assertThat(r.errores()).extracting(Importacion.ErrorFila::linea).containsExactly(2, 4, 5, 6, 7);
    }

    // Informe de pruebas (problema 3): el documento tiene que ser único también al importar.

    @Test
    void unaFilaNuevaConElDocumentoDeOtroDonanteEsUnErrorDeEsaFila() {
        importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Ana Pérez,ana@mail.com,"));
        Importacion r = importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Otra Persona,otra@mail.com,",
                "HUMANA,DNI,87654321,Beto Ruiz,beto@mail.com,"));

        assertThat(r.creados()).isEqualTo(1);
        assertThat(r.conError()).isEqualTo(1);
        assertThat(r.errores()).singleElement().satisfies(e -> {
            assertThat(e.linea()).isEqualTo(2);
            assertThat(e.mensaje()).contains("documento");
        });
        assertThat(donantes.datos).hasSize(2);
    }

    @Test
    void dosFilasDelArchivoConElMismoDocumentoYDistintoEmailNoCreanDosDonantes() {
        Importacion r = importar(List.of("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono",
                "HUMANA,DNI,12345678,Ana Pérez,ana@mail.com,",
                "HUMANA,DNI,12345678,Ana Duplicada,ana2@mail.com,"));

        assertThat(r.creados()).isEqualTo(1);
        assertThat(r.errores()).extracting(Importacion.ErrorFila::linea).containsExactly(3);
        assertThat(donantes.datos).hasSize(1);
    }

    @Test
    void unArchivoConEncabezadoInvalidoFallaConMensajeClaro() {
        Importacion r = importar(List.of("nombre;apellido", "x;y"));
        assertThat(r.estado()).isEqualTo(Importacion.Estado.FALLIDA);
        assertThat(r.detalleFallo()).contains("Encabezado");
    }
}
