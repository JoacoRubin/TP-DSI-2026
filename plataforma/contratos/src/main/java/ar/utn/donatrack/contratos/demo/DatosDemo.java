package ar.utn.donatrack.contratos.demo;

import ar.utn.donatrack.contratos.depositos.Deposito;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * Identificadores fijos de los datos de demostración (perfil "local"). Cada servicio siembra
 * SU parte de los datos; estos IDs garantizan que las referencias entre servicios coincidan.
 */
public final class DatosDemo {

    public static final String CLAVE_DEMO = "Demo1234!";

    public static final UUID ADMIN = UUID.fromString("00000000-0000-0000-0000-00000000a001");
    public static final String ADMIN_EMAIL = "admin@donatrack.org";

    public static final UUID CHOFER = UUID.fromString("00000000-0000-0000-0000-00000000c001");
    public static final String CHOFER_EMAIL = "chofer@donatrack.org";

    public static final UUID CAMION_1 = UUID.fromString("00000000-0000-0000-0000-0000000ca001");
    public static final String CAMION_1_PATENTE = "AE123BC";
    public static final UUID CAMION_2 = UUID.fromString("00000000-0000-0000-0000-0000000ca002");
    public static final String CAMION_2_PATENTE = "AF456DE";

    public static final String CHOFER_MOZART_EMAIL = "chofer.mozart@donatrack.org";

    /** Un chofer por camión demo: sin el de Mozart, las rutas de esa sede no se podían iniciar. */
    public record ChoferDemo(String email, String nombre, String patente) {
    }

    public static final List<ChoferDemo> CHOFERES = List.of(
            new ChoferDemo(CHOFER_EMAIL, "Carlos Chofer", CAMION_1_PATENTE),
            new ChoferDemo(CHOFER_MOZART_EMAIL, "Marta Chofer", CAMION_2_PATENTE));

    public static final UUID DONANTE_ANA = UUID.fromString("00000000-0000-0000-0000-0000000d0001");
    /**
     * Los fideos de Ana: la donación que se asigna, viaja y se entrega en el recorrido de la presentación.
     * La reparte siempre el camión 1 (Medrano), el de chofer@donatrack.org.
     */
    public static final UUID DONACION_RECORRIDO = UUID.fromString("00000000-0000-0000-0000-0000000f0011");
    public static final String DONANTE_ANA_EMAIL = "ana@donatrack.org";
    public static final UUID DONANTE_ARCOS = UUID.fromString("00000000-0000-0000-0000-0000000d0002");
    public static final String DONANTE_ARCOS_EMAIL = "contacto@arcosplateados.com";

    public static final UUID ENTIDAD_ESCUELA = UUID.fromString("00000000-0000-0000-0000-0000000e0001");
    public static final String ENTIDAD_ESCUELA_EMAIL = "escuela10@donatrack.org";
    public static final UUID ENTIDAD_COMEDOR = UUID.fromString("00000000-0000-0000-0000-0000000e0002");
    public static final String ENTIDAD_COMEDOR_EMAIL = "comedor@donatrack.org";
    public static final UUID ENTIDAD_HOGAR = UUID.fromString("00000000-0000-0000-0000-0000000e0003");
    public static final String ENTIDAD_HOGAR_EMAIL = "hogar@donatrack.org";

    // ---- Volumen medio para la entrega final: más donantes y entidades con historia propia.
    public static final UUID DONANTE_MARTIN = id("d0003");
    public static final UUID DONANTE_LUCIA = id("d0004");
    public static final UUID DONANTE_DIEGO = id("d0005");
    public static final UUID DONANTE_VALENTINA = id("d0006");
    public static final UUID DONANTE_JAVIER = id("d0007");
    public static final UUID DONANTE_CAMILA = id("d0008");
    public static final UUID DONANTE_MANOS_UNIDAS = id("d0009");
    public static final UUID DONANTE_LA_ESTRELLA = id("d0010");

    public static final UUID ENTIDAD_MERENDERO = id("e0004");
    public static final UUID ENTIDAD_BIBLIOTECA = id("e0005");
    public static final UUID ENTIDAD_ANCIANOS = id("e0006");
    public static final UUID ENTIDAD_ISLA_MACIEL = id("e0007");
    public static final UUID ENTIDAD_BARRIO_MITRE = id("e0008");

    /**
     * Un donante demo. Los enums del dominio viajan como texto ({@code genero}, {@code tipoJuridica}) porque
     * contratos no depende de ningún servicio. Para una persona jurídica, {@code nombre} es la razón social.
     */
    public record DonanteDemo(UUID id, String email, boolean humana, String nombre, String apellido, String documento,
                              int edad, String genero, String tipoJuridica, String rubro, String representante,
                              String telefono, String calle, String numero, String localidad, String codigoPostal,
                              double latitud, double longitud, int diasDeAntiguedad, boolean difusion) {

        public String nombreCompleto() {
            return humana ? nombre + " " + apellido : nombre;
        }
    }

    private static DonanteDemo humano(UUID id, String email, String nombre, String apellido, String dni, int edad,
                                      String genero, String telefono, String calle, String numero, String localidad,
                                      String cp, double lat, double lon, int antiguedad, boolean difusion) {
        return new DonanteDemo(id, email, true, nombre, apellido, dni, edad, genero, null, null, null, telefono,
                calle, numero, localidad, cp, lat, lon, antiguedad, difusion);
    }

    private static DonanteDemo juridico(UUID id, String email, String razonSocial, String tipo, String rubro, String cuit,
                                        String representante, String telefono, String calle, String numero,
                                        String localidad, String cp, double lat, double lon, int antiguedad) {
        return new DonanteDemo(id, email, false, razonSocial, null, cuit, 0, null, tipo, rubro, representante, telefono,
                calle, numero, localidad, cp, lat, lon, antiguedad, false);
    }

    /** Todos los donantes demo; cada servicio siembra su parte (cuenta, perfil, registro). */
    public static final List<DonanteDemo> DONANTES = List.of(
            humano(DONANTE_ANA, DONANTE_ANA_EMAIL, "Ana", "Pérez", "30123456", 34, "FEMENINO", "+54 11 5555-5555",
                    "Medrano", "951", "CABA", "C1179AAQ", -34.5986, -58.4202, 120, true),
            juridico(DONANTE_ARCOS, DONANTE_ARCOS_EMAIL, "Arcos Plateados S.A.", "EMPRESA", "Gastronomía", "30-71234567-1",
                    "Laura Gómez", "+54 11 4444-4444", "Av. Corrientes", "3200", "CABA", "C1193AAF", -34.6045, -58.4108, 60),
            humano(DONANTE_MARTIN, "martin@donatrack.org", "Martín", "Gómez", "28456123", 41, "MASCULINO",
                    "+54 11 4123-9876", "Av. Cabildo", "2150", "CABA", "C1428AAP", -34.5627, -58.4565, 200, true),
            humano(DONANTE_LUCIA, "lucia@donatrack.org", "Lucía", "Fernández", "32789456", 29, "FEMENINO",
                    "+54 11 4789-1122", "Av. Rivadavia", "5400", "CABA", "C1424CEU", -34.6235, -58.4395, 190, true),
            humano(DONANTE_DIEGO, "diego@donatrack.org", "Diego", "Romero", "27654321", 47, "MASCULINO",
                    "+54 11 4567-3344", "Av. San Martín", "3100", "CABA", "C1416CRA", -34.6040, -58.4840, 170, false),
            humano(DONANTE_VALENTINA, "valentina@donatrack.org", "Valentina", "Sosa", "38123987", 24, "FEMENINO",
                    "+54 11 4321-5566", "Av. Pueyrredón", "1500", "CABA", "C1118AAT", -34.5945, -58.4011, 160, true),
            humano(DONANTE_JAVIER, "javier@donatrack.org", "Javier", "Torres", "25987654", 52, "MASCULINO",
                    "+54 11 4654-7788", "Av. Mitre", "750", "Avellaneda", "B1870", -34.6627, -58.3650, 150, false),
            humano(DONANTE_CAMILA, "camila@donatrack.org", "Camila", "Benítez", "40111222", 21, "NO_BINARIO",
                    "+54 11 4890-9900", "Av. Maipú", "1800", "Vicente López", "B1638", -34.5250, -58.4800, 140, true),
            juridico(DONANTE_MANOS_UNIDAS, "manosunidas@donatrack.org", "Fundación Manos Unidas", "ONG", "Asistencia social",
                    "30-70999888-5", "Pablo Ruiz", "+54 11 4300-1200", "Defensa", "1200", "CABA", "C1143AAH",
                    -34.6240, -58.3710, 210),
            juridico(DONANTE_LA_ESTRELLA, "laestrella@donatrack.org", "Supermercados La Estrella S.R.L.", "EMPRESA",
                    "Comercio minorista", "30-71555444-1", "Sofía Medina", "+54 11 4700-3400", "Av. Triunvirato",
                    "4300", "CABA", "C1431FBF", -34.5770, -58.4830, 180));

    /** Una entidad beneficiaria demo (mismos ids en Donaciones, Logística y Autenticación). */
    public record EntidadDemo(UUID id, String email, String razonSocial, String telefono, String calle, String numero,
                              String localidad, String codigoPostal, double latitud, double longitud) {

        public String direccion() {
            return calle + " " + numero + ", " + localidad;
        }
    }

    public static final List<EntidadDemo> ENTIDADES = List.of(
            new EntidadDemo(ENTIDAD_ESCUELA, ENTIDAD_ESCUELA_EMAIL, "Escuela Rural N°10", "+54 2226 43-1010",
                    "Ruta 6", "km 32", "Cañuelas", "1814", -35.0516, -58.7609),
            new EntidadDemo(ENTIDAD_COMEDOR, ENTIDAD_COMEDOR_EMAIL, "Comedor Escobar Sonrisas", "+54 348 442-2020",
                    "Tapia de Cruz", "650", "Belén de Escobar", "1625", -34.3489, -58.7956),
            new EntidadDemo(ENTIDAD_HOGAR, ENTIDAD_HOGAR_EMAIL, "Hogar de Niños Medrano", "+54 11 4981-3030",
                    "Av. Díaz Vélez", "4100", "CABA", "C1200", -34.6078, -58.4290),
            new EntidadDemo(ENTIDAD_MERENDERO, "merendero@donatrack.org", "Merendero Los Pibitos", "+54 11 4641-2200",
                    "Av. Rivadavia", "11500", "CABA", "C1408AAN", -34.6390, -58.5230),
            new EntidadDemo(ENTIDAD_BIBLIOTECA, "biblioteca@donatrack.org", "Biblioteca Popular Villa Lugano",
                    "+54 11 4601-7788", "Av. Larrazábal", "4200", "CABA", "C1439", -34.6740, -58.4740),
            new EntidadDemo(ENTIDAD_ANCIANOS, "ancianos@donatrack.org", "Hogar de Ancianos San José", "+54 221 421-5500",
                    "Calle 7", "1050", "La Plata", "B1900", -34.9205, -57.9536),
            new EntidadDemo(ENTIDAD_ISLA_MACIEL, "islamaciel@donatrack.org", "Centro Comunitario Isla Maciel",
                    "+54 11 4201-3344", "Pedro de Mendoza", "4800", "Dock Sud", "B1871", -34.6420, -58.3590),
            new EntidadDemo(ENTIDAD_BARRIO_MITRE, "barriomitre@donatrack.org", "Cooperativa Barrio Mitre",
                    "+54 11 4542-6611", "Av. General Paz", "11200", "CABA", "C1430", -34.5520, -58.4920));

    /** Donaciones históricas ya entregadas (aparecen en la landing, galería y mapa público). */
    public static final UUID DONACION_HISTORICA_1 = UUID.fromString("00000000-0000-0000-0000-0000000f0001");
    public static final UUID DONACION_HISTORICA_2 = UUID.fromString("00000000-0000-0000-0000-0000000f0002");

    /**
     * Una donación de la historia demo. Donaciones la crea, Incentivos registra su actividad con el
     * MISMO id y Logística crea su entrega si está entregada: así el panel del donante, su listado,
     * sus insignias y el mapa público cuentan lo mismo.
     *
     * @param mesesAtras si es mayor que 0, se registró el día 12 de ese mes; si no, hace {@code diasAtras} días
     * @param usado      sólo importa en categorías que exigen estado de uso
     * @param venceEnMeses sólo para perecederos (null si no lo es)
     * @param entregadaA entidad que la recibió, o null si sigue en el depósito
     */
    public record DonacionDemo(UUID id, UUID cargaId, UUID donanteId, int mesesAtras, int diasAtras,
                               String categoria, String subcategoria, String bien, int cantidad, String unidad,
                               boolean usado, Integer venceEnMeses, UUID entregadaA) {

        public Instant registradaEn(Clock reloj) {
            if (mesesAtras > 0) {
                return YearMonth.now(reloj).minusMonths(mesesAtras).atDay(12).atStartOfDay(reloj.getZone()).toInstant();
            }
            return reloj.instant().minus(Duration.ofDays(diasAtras));
        }

        public Instant entregadaEn(Clock reloj) {
            return registradaEn(reloj).plus(Duration.ofDays(3));
        }

        public boolean entregada() {
            return entregadaA != null;
        }

        /**
         * Las entregas se reparten entre los dos camiones; Donaciones y Logística usan la misma regla.
         * La donación del recorrido va siempre en el camión del chofer demo.
         */
        public UUID camion() {
            if (DONACION_RECORRIDO.equals(id)) {
                return CAMION_1;
            }
            return Math.floorMod(id.hashCode(), 2) == 0 ? CAMION_1 : CAMION_2;
        }

        public String patente() {
            return camion().equals(CAMION_1) ? CAMION_1_PATENTE : CAMION_2_PATENTE;
        }

        /** Depósito donde se recibió: el del camión que la reparte. */
        public Deposito deposito() {
            return depositoDelCamion(camion());
        }

        /** Un {@code venceEnMeses} negativo marca un perecedero que venció en el depósito, a N meses de ingresar. */
        public boolean vencida() {
            return venceEnMeses != null && venceEnMeses < 0;
        }

        public LocalDate vencimiento(Clock reloj) {
            if (venceEnMeses == null) {
                return null;
            }
            if (vencida()) {
                return registradaEn(reloj).atZone(reloj.getZone()).toLocalDate().plusMonths(-venceEnMeses);
            }
            return LocalDate.now(reloj).plusMonths(venceEnMeses);
        }

        public String titulo() {
            return cantidad + " " + unidad + " de " + subcategoria;
        }
    }

    /** El camión 1 sale de Medrano y el 2 del Campus Mozart. */
    public static Deposito depositoDelCamion(UUID camion) {
        return CAMION_2.equals(camion) ? Deposito.MOZART : Deposito.MEDRANO;
    }

    private static UUID id(String sufijo) {
        return UUID.fromString("00000000-0000-0000-0000-0000000" + sufijo);
    }

    private static final UUID CARGA_ANA_ALIMENTOS = id("b0001");
    private static final UUID CARGA_ARCOS_MUDANZA = id("b0002");

    /** Toda la historia demo, en orden cronológico por donante. */
    public static final List<DonacionDemo> HISTORIA = List.of(
            // Ana: una donación por mes desde julio. Cada mes completa una misión (en orden): jul Primer paso +
            // Manos que llegan, ago Constancia, sep Versátil, oct Hábil donador/a (>50 bienes), nov Impacto real
            // (5 recibidas). Así el ranking del mes cerrado (lo que muestra la portada) no queda vacío.
            new DonacionDemo(id("f0003"), id("b0103"), DONANTE_ANA, 4, 0, "Vestimenta", "Ropa infantil",
                    "Conjuntos de ropa infantil", 15, "unidades", false, null, ENTIDAD_HOGAR),
            new DonacionDemo(id("f0004"), id("b0104"), DONANTE_ANA, 3, 0, "Útiles escolares", "Cuadernos",
                    "Cuadernos rayados", 40, "unidades", false, null, ENTIDAD_ESCUELA),
            new DonacionDemo(id("f0005"), id("b0105"), DONANTE_ANA, 2, 0, "Abrigo y descanso", "Sábanas",
                    "Juegos de sábanas", 10, "unidades", false, null, ENTIDAD_HOGAR),
            new DonacionDemo(id("f0006"), id("b0106"), DONANTE_ANA, 1, 0, "Útiles escolares", "Mochilas",
                    "Mochilas escolares", 60, "unidades", false, null, ENTIDAD_ESCUELA),
            // ... las frazadas de este mes, ya entregadas ...
            new DonacionDemo(DONACION_HISTORICA_1, id("b0101"), DONANTE_ANA, 0, 8, "Abrigo y descanso", "Frazadas",
                    "Frazadas de abrigo", 20, "unidades", false, null, ENTIDAD_HOGAR),
            // ... y una carga de alimentos de hoy (más de 50 bienes), en el depósito.
            new DonacionDemo(DONACION_RECORRIDO, CARGA_ANA_ALIMENTOS, DONANTE_ANA, 0, 0, "Alimentos", "Fideos secos",
                    "Fideos secos tirabuzón", 100, "paquetes", false, 6, null),
            new DonacionDemo(id("f0012"), CARGA_ANA_ALIMENTOS, DONANTE_ANA, 0, 0, "Alimentos", "Puré de tomate",
                    "Puré de tomate tetra-pack", 50, "unidades", false, 4, null),
            // Arcos Plateados: bancos entregados y la mudanza de la oficina en el depósito.
            new DonacionDemo(DONACION_HISTORICA_2, id("b0102"), DONANTE_ARCOS, 0, 15, "Mobiliario", "Bancos escolares",
                    "Bancos de madera", 10, "unidades", true, null, ENTIDAD_ESCUELA),
            new DonacionDemo(id("f0013"), CARGA_ARCOS_MUDANZA, DONANTE_ARCOS, 0, 0, "Mobiliario", "Sillas",
                    "Silla de oficina", 6, "unidades", true, null, null),
            new DonacionDemo(id("f0014"), CARGA_ARCOS_MUDANZA, DONANTE_ARCOS, 0, 0, "Mobiliario", "Mesas",
                    "Mesa rectangular", 1, "unidades", true, null, null),

            // ---- Seis meses de actividad del resto de los donantes (una carga por donación).
            // Hace 6 meses
            d("f0101", DONANTE_MARTIN, 6, 0, "Vestimenta", "Camperas de abrigo", "Camperas de abrigo talle adulto", 12, "unidades", true, null, ENTIDAD_HOGAR),
            d("f0102", DONANTE_MANOS_UNIDAS, 6, 0, "Alimentos", "Arroz", "Arroz largo fino 1 kg", 80, "paquetes", false, 8, ENTIDAD_COMEDOR),
            d("f0103", DONANTE_LUCIA, 6, 0, "Útiles escolares", "Cuadernos", "Cuadernos tapa dura", 30, "unidades", false, null, ENTIDAD_BIBLIOTECA),
            // Hace 5 meses
            d("f0104", DONANTE_DIEGO, 5, 0, "Mobiliario", "Estanterías", "Estanterías metálicas", 4, "unidades", true, null, ENTIDAD_BIBLIOTECA),
            d("f0105", DONANTE_LA_ESTRELLA, 5, 0, "Alimentos", "Leche en polvo", "Leche en polvo 800 g", 60, "unidades", false, 10, ENTIDAD_MERENDERO),
            d("f0106", DONANTE_MARTIN, 5, 0, "Abrigo y descanso", "Frazadas", "Frazadas de polar", 15, "unidades", false, null, ENTIDAD_ANCIANOS),
            d("f0107", DONANTE_VALENTINA, 5, 0, "Higiene", "Pañales", "Pañales talle G", 20, "paquetes", false, 12, ENTIDAD_HOGAR),
            // Hace 4 meses
            d("f0108", DONANTE_JAVIER, 4, 0, "Mobiliario", "Mesas", "Mesas plegables", 3, "unidades", true, null, ENTIDAD_ISLA_MACIEL),
            d("f0109", DONANTE_CAMILA, 4, 0, "Vestimenta", "Calzado", "Zapatillas talles 30 a 36", 18, "pares", false, null, ENTIDAD_ESCUELA),
            d("f0110", DONANTE_MANOS_UNIDAS, 4, 0, "Alimentos", "Legumbres secas", "Lentejas 500 g", 50, "paquetes", false, 9, ENTIDAD_MERENDERO),
            d("f0111", DONANTE_LUCIA, 4, 0, "Higiene", "Jabón", "Jabón de tocador", 40, "unidades", false, 18, ENTIDAD_ANCIANOS),
            d("f0112", DONANTE_LA_ESTRELLA, 4, 0, "Alimentos", "Aceite vegetal", "Aceite de girasol 1,5 L", 36, "botellas", false, 10, ENTIDAD_COMEDOR),
            // Hace 3 meses
            d("f0113", DONANTE_DIEGO, 3, 0, "Vestimenta", "Remeras", "Remeras de algodón", 25, "unidades", false, null, ENTIDAD_BARRIO_MITRE),
            d("f0114", DONANTE_VALENTINA, 3, 0, "Útiles escolares", "Lápices y lapiceras", "Cajas de lápices de colores", 30, "cajas", false, null, ENTIDAD_ESCUELA),
            d("f0115", DONANTE_MARTIN, 3, 0, "Alimentos", "Fideos secos", "Fideos guiseros", 40, "paquetes", false, 8, ENTIDAD_ISLA_MACIEL),
            d("f0116", DONANTE_JAVIER, 3, 0, "Abrigo y descanso", "Colchones", "Colchones de una plaza", 4, "unidades", false, null, ENTIDAD_ANCIANOS),
            d("f0117", DONANTE_CAMILA, 3, 0, "Alimentos", "Leche en polvo", "Leche en polvo 400 g", 24, "unidades", false, -1, null),
            d("f0118", DONANTE_MANOS_UNIDAS, 3, 0, "Higiene", "Artículos de limpieza", "Lavandina 1 L", 30, "botellas", false, 12, ENTIDAD_BARRIO_MITRE),
            d("f0133", DONANTE_LA_ESTRELLA, 3, 0, "Alimentos", "Leche en polvo", "Leche en polvo 800 g", 30, "unidades", false, -1, null),
            // Hace 2 meses
            d("f0119", DONANTE_LUCIA, 2, 0, "Vestimenta", "Pantalones", "Pantalones de jogging", 20, "unidades", false, null, ENTIDAD_MERENDERO),
            d("f0120", DONANTE_DIEGO, 2, 0, "Alimentos", "Arroz", "Arroz 1 kg", 50, "paquetes", false, 9, ENTIDAD_BARRIO_MITRE),
            d("f0121", DONANTE_LA_ESTRELLA, 2, 0, "Alimentos", "Puré de tomate", "Puré de tomate 520 g", 48, "unidades", false, 8, ENTIDAD_ISLA_MACIEL),
            d("f0122", DONANTE_VALENTINA, 2, 0, "Mobiliario", "Sillas", "Sillas de plástico", 10, "unidades", true, null, ENTIDAD_COMEDOR),
            d("f0123", DONANTE_JAVIER, 2, 0, "Útiles escolares", "Mochilas", "Mochilas escolares", 15, "unidades", false, null, ENTIDAD_BIBLIOTECA),
            d("f0124", DONANTE_MARTIN, 2, 0, "Alimentos", "Legumbres secas", "Garbanzos 500 g", 20, "paquetes", false, -1, null),
            d("f0125", DONANTE_CAMILA, 2, 0, "Vestimenta", "Ropa infantil", "Bodies y enteritos", 30, "unidades", false, null, ENTIDAD_HOGAR),
            // El mes pasado (el que muestra el podio de la portada)
            d("f0126", DONANTE_MARTIN, 1, 0, "Útiles escolares", "Cuadernos", "Cuadernos A4", 50, "unidades", false, null, ENTIDAD_ESCUELA),
            d("f0127", DONANTE_LUCIA, 1, 0, "Abrigo y descanso", "Frazadas", "Frazadas de abrigo", 10, "unidades", false, null, ENTIDAD_MERENDERO),
            d("f0128", DONANTE_DIEGO, 1, 0, "Alimentos", "Fideos secos", "Fideos spaghetti", 60, "paquetes", false, 10, ENTIDAD_COMEDOR),
            d("f0129", DONANTE_VALENTINA, 1, 0, "Vestimenta", "Camperas de abrigo", "Camperas infantiles", 14, "unidades", true, null, ENTIDAD_ISLA_MACIEL),
            d("f0130", DONANTE_CAMILA, 1, 0, "Higiene", "Pañales", "Pañales talle M", 25, "paquetes", false, 14, ENTIDAD_HOGAR),
            d("f0131", DONANTE_MANOS_UNIDAS, 1, 0, "Alimentos", "Leche en polvo", "Leche en polvo 800 g", 40, "unidades", false, 9, ENTIDAD_ANCIANOS),
            d("f0132", DONANTE_JAVIER, 1, 0, "Mobiliario", "Bancos escolares", "Bancos escolares", 8, "unidades", true, null, ENTIDAD_ESCUELA),
            // Entregadas en los últimos días
            d("f0134", DONANTE_VALENTINA, 0, 10, "Útiles escolares", "Mochilas", "Mochilas con útiles", 20, "unidades", false, null, ENTIDAD_BARRIO_MITRE),
            d("f0135", DONANTE_LUCIA, 0, 6, "Alimentos", "Arroz", "Arroz 1 kg", 40, "paquetes", false, 10, ENTIDAD_MERENDERO),
            d("f0136", DONANTE_MANOS_UNIDAS, 0, 12, "Abrigo y descanso", "Sábanas", "Juegos de sábanas", 20, "unidades", false, null, ENTIDAD_ANCIANOS),
            // En el depósito, esperando asignación
            d("f0137", DONANTE_MARTIN, 0, 2, "Alimentos", "Leche en polvo", "Leche en polvo 800 g", 30, "unidades", false, 8, null),
            d("f0138", DONANTE_LUCIA, 0, 3, "Vestimenta", "Camperas de abrigo", "Camperas de abrigo", 8, "unidades", true, null, null),
            d("f0139", DONANTE_DIEGO, 0, 1, "Mobiliario", "Sillas", "Sillas de madera", 12, "unidades", true, null, null),
            d("f0140", DONANTE_VALENTINA, 0, 5, "Higiene", "Jabón", "Jabón de tocador", 50, "unidades", false, 18, null),
            d("f0141", DONANTE_JAVIER, 0, 4, "Útiles escolares", "Lápices y lapiceras", "Lapiceras azules", 40, "cajas", false, null, null),
            d("f0142", DONANTE_CAMILA, 0, 0, "Abrigo y descanso", "Frazadas", "Frazadas de lana", 6, "unidades", false, null, null),
            d("f0143", DONANTE_LA_ESTRELLA, 0, 1, "Alimentos", "Fideos secos", "Fideos secos 500 g", 120, "paquetes", false, 9, null),
            d("f0144", DONANTE_MANOS_UNIDAS, 0, 7, "Higiene", "Pañales", "Pañales para adultos", 30, "paquetes", false, 12, null));

    /**
     * Etapa en la que una donación "en curso" queda quieta para la demo, con el estado que le corresponde
     * en Donaciones y el de su entrega en Logística (como texto: este módulo no conoce los enums de cada
     * servicio). "En planificación" no está: dura lo que tarda en responder el planificador.
     */
    public enum Etapa {
        ASIGNADA("ASIGNADA", "PENDIENTE"),
        PLANIFICADA("LISTA_PARA_ENTREGAR", "PLANIFICADA"),
        EN_CAMINO("EN_TRASLADO", "EN_TRASLADO"),
        NO_RECIBIDA("ENTREGA_FALLIDA", "NO_RECIBIDA"),
        CANCELADA("EN_DEPOSITO", "CANCELADA");

        private final String estadoDonacion;
        private final String estadoEntrega;

        Etapa(String estadoDonacion, String estadoEntrega) {
            this.estadoDonacion = estadoDonacion;
            this.estadoEntrega = estadoEntrega;
        }

        public String estadoDonacion() { return estadoDonacion; }
        public String estadoEntrega() { return estadoEntrega; }
    }

    /** Zona horaria de las fechas de la demo. */
    public static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    /** Día en que llegan a destino los camiones en camino (la presentación es antes). */
    public static final LocalDate LLEGADA_EN_CAMINO = LocalDate.of(2026, 12, 15);

    /** Un camión de la flota demo. */
    public record CamionDemo(UUID id, String patente, Deposito deposito) {
    }

    public static final CamionDemo CAMION_MOZART = new CamionDemo(CAMION_2, CAMION_2_PATENTE, Deposito.MOZART);

    /**
     * Camiones que están de viaje hasta el 15/12: se siembran como no disponibles para rutas, así el planificador
     * no los toma (sobre todo en Medrano, donde la demo de Ana tiene que caer en el camión 1).
     */
    public static final List<CamionDemo> CAMIONES_DE_VIAJE = List.of(
            new CamionDemo(id("ca003"), "AG201MZ", Deposito.MOZART), new CamionDemo(id("ca004"), "AG202MZ", Deposito.MOZART),
            new CamionDemo(id("ca005"), "AG203MZ", Deposito.MOZART), new CamionDemo(id("ca006"), "AG204MZ", Deposito.MOZART),
            new CamionDemo(id("ca007"), "AG205MZ", Deposito.MOZART), new CamionDemo(id("ca008"), "AG206MZ", Deposito.MOZART),
            new CamionDemo(id("ca009"), "AG207MZ", Deposito.MOZART),
            new CamionDemo(id("ca010"), "AH301MD", Deposito.MEDRANO), new CamionDemo(id("ca011"), "AH302MD", Deposito.MEDRANO),
            new CamionDemo(id("ca012"), "AH303MD", Deposito.MEDRANO), new CamionDemo(id("ca013"), "AH304MD", Deposito.MEDRANO),
            new CamionDemo(id("ca014"), "AH305MD", Deposito.MEDRANO), new CamionDemo(id("ca015"), "AH306MD", Deposito.MEDRANO),
            new CamionDemo(id("ca016"), "AH307MD", Deposito.MEDRANO), new CamionDemo(id("ca017"), "AH308MD", Deposito.MEDRANO),
            new CamionDemo(id("ca018"), "AG208MZ", Deposito.MOZART), new CamionDemo(id("ca019"), "AG209MZ", Deposito.MOZART),
            new CamionDemo(id("ca020"), "AH309MD", Deposito.MEDRANO), new CamionDemo(id("ca021"), "AH310MD", Deposito.MEDRANO));

    private static CamionDemo deViaje(String patente) {
        return CAMIONES_DE_VIAJE.stream().filter(c -> c.patente().equals(patente)).findFirst().orElseThrow();
    }

    /**
     * Una donación "en curso" para la demo. Las quietas (asignada, planificada, no recibida, cancelada) salen de
     * Mozart en el camión 2. Las que están en camino van cada una en su camión, rumbo a su entidad, y llegan el
     * 15/12 en tiempo real: cada entidad recibe dos (uno de cada sede).
     *
     * @param destino   entidad a la que se asignó (en CANCELADA, la que tenía antes de volver al depósito)
     * @param vehiculo  camión que la lleva
     * @param salioHace cuánto antes de generar los datos salió el camión (sólo en camino)
     * @param llegaA    hora del 15/12 a la que llega (sólo en camino)
     */
    public record EnCursoDemo(DonacionDemo donacion, Etapa etapa, UUID destino, CamionDemo vehiculo,
                              Duration salioHace, LocalTime llegaA) {

        static EnCursoDemo quieta(DonacionDemo d, Etapa etapa, UUID destino) {
            return new EnCursoDemo(d, etapa, destino, CAMION_MOZART, null, null);
        }

        static EnCursoDemo enCamino(DonacionDemo d, UUID destino, CamionDemo camion, int salioHaceHoras, LocalTime llegaA) {
            return new EnCursoDemo(d, Etapa.EN_CAMINO, destino, camion, Duration.ofHours(salioHaceHoras), llegaA);
        }

        public UUID camion() { return vehiculo.id(); }
        public String patente() { return vehiculo.patente(); }
        public Deposito deposito() { return vehiculo.deposito(); }

        /** Cuándo salió el camión, contado desde el momento en que se generan los datos. */
        public Instant salida(Clock reloj) {
            return reloj.instant().minus(salioHace);
        }

        /** Cuándo llega a la entidad: el 15/12 a su hora. */
        public Instant llegada() {
            return LLEGADA_EN_CAMINO.atTime(llegaA).atZone(ZONA).toInstant();
        }

        /** El viaje de la sede a la entidad, para ubicar el camión en cada instante. */
        public ViajesDemo.Tramo tramo(Clock reloj) {
            EntidadDemo e = ENTIDADES.stream().filter(x -> x.id().equals(destino)).findFirst().orElseThrow();
            return new ViajesDemo.Tramo(deposito().latitud(), deposito().longitud(), e.latitud(), e.longitud(),
                    salida(reloj), llegada());
        }
    }

    /** Un punto del recorrido GPS sembrado. */
    public record PosicionDemo(double latitud, double longitud, double velocidadKmh, Instant registradaEn) {
    }

    public static final List<EnCursoDemo> EN_CURSO = List.of(
            // La primera la usan el README y el clip 1 del guion: las camperas de Martín al Hogar, en el AF456DE.
            EnCursoDemo.enCamino(d("f0201", DONANTE_MARTIN, 0, 3, "Vestimenta", "Camperas de abrigo",
                    "Camperas de abrigo talle niño", 10, "unidades", true, null, null), ENTIDAD_HOGAR, CAMION_MOZART, 6, LocalTime.of(10, 0)),
            EnCursoDemo.quieta(d("f0202", DONANTE_DIEGO, 0, 1, "Alimentos", "Arroz",
                    "Arroz largo fino 1 kg", 30, "paquetes", false, 9, null), Etapa.ASIGNADA, ENTIDAD_MERENDERO),
            EnCursoDemo.quieta(d("f0203", DONANTE_VALENTINA, 0, 3, "Útiles escolares", "Cuadernos",
                    "Cuadernos tapa blanda", 25, "unidades", false, null, null), Etapa.PLANIFICADA, ENTIDAD_BIBLIOTECA),
            EnCursoDemo.quieta(d("f0204", DONANTE_CAMILA, 0, 4, "Higiene", "Jabón",
                    "Jabón blanco en pan", 30, "unidades", false, 18, null), Etapa.NO_RECIBIDA, ENTIDAD_ISLA_MACIEL),
            EnCursoDemo.quieta(d("f0205", DONANTE_JAVIER, 0, 5, "Mobiliario", "Mesas",
                    "Mesa de comedor", 2, "unidades", true, null, null), Etapa.CANCELADA, ENTIDAD_BARRIO_MITRE),
            // Dos camiones o más en camino a cada entidad (de las dos sedes) y dos por donante, Ana incluida. Llegan el 15/12.
            EnCursoDemo.enCamino(d("f0213", DONANTE_LUCIA, 0, 4, "Vestimenta", "Ropa infantil",
                    "Conjuntos de ropa infantil", 20, "unidades", false, null, null), ENTIDAD_HOGAR, deViaje("AH301MD"), 30, LocalTime.of(15, 30)),
            EnCursoDemo.enCamino(d("f0206", DONANTE_LUCIA, 0, 3, "Útiles escolares", "Mochilas",
                    "Mochilas escolares", 20, "unidades", false, null, null), ENTIDAD_ESCUELA, deViaje("AG201MZ"), 20, LocalTime.of(11, 0)),
            EnCursoDemo.enCamino(d("f0214", DONANTE_DIEGO, 0, 3, "Útiles escolares", "Cuadernos",
                    "Cuadernos rayados", 40, "unidades", false, null, null), ENTIDAD_ESCUELA, deViaje("AH302MD"), 8, LocalTime.of(16, 0)),
            EnCursoDemo.enCamino(d("f0207", DONANTE_ARCOS, 0, 4, "Alimentos", "Fideos secos",
                    "Fideos guiseros 500 g", 60, "paquetes", false, 10, null), ENTIDAD_COMEDOR, deViaje("AH303MD"), 26, LocalTime.of(9, 30)),
            EnCursoDemo.enCamino(d("f0215", DONANTE_LA_ESTRELLA, 0, 3, "Alimentos", "Arroz",
                    "Arroz largo fino 1 kg", 50, "paquetes", false, 9, null), ENTIDAD_COMEDOR, deViaje("AG202MZ"), 4, LocalTime.of(17, 0)),
            EnCursoDemo.enCamino(d("f0208", DONANTE_LA_ESTRELLA, 0, 3, "Alimentos", "Leche en polvo",
                    "Leche en polvo 800 g", 40, "unidades", false, 8, null), ENTIDAD_MERENDERO, deViaje("AH304MD"), 12, LocalTime.of(12, 0)),
            EnCursoDemo.enCamino(d("f0216", DONANTE_ANA, 0, 4, "Alimentos", "Puré de tomate",
                    "Puré de tomate 520 g", 36, "unidades", false, 12, null), ENTIDAD_MERENDERO, deViaje("AG203MZ"), 18, LocalTime.of(14, 0)),
            EnCursoDemo.enCamino(d("f0209", DONANTE_DIEGO, 0, 3, "Útiles escolares", "Lápices y lapiceras",
                    "Cajas de lápices de colores", 30, "cajas", false, null, null), ENTIDAD_BIBLIOTECA, deViaje("AG204MZ"), 3, LocalTime.of(10, 30)),
            EnCursoDemo.enCamino(d("f0217", DONANTE_ARCOS, 0, 4, "Mobiliario", "Sillas",
                    "Sillas apilables", 10, "unidades", true, null, null), ENTIDAD_BIBLIOTECA, deViaje("AH305MD"), 22, LocalTime.of(13, 0)),
            EnCursoDemo.enCamino(d("f0210", DONANTE_MARTIN, 0, 4, "Abrigo y descanso", "Frazadas",
                    "Frazadas de polar", 25, "unidades", false, null, null), ENTIDAD_ANCIANOS, deViaje("AG205MZ"), 28, LocalTime.of(9, 0)),
            EnCursoDemo.enCamino(d("f0218", DONANTE_JAVIER, 0, 3, "Abrigo y descanso", "Sábanas",
                    "Juegos de sábanas de 1 plaza", 15, "unidades", false, null, null), ENTIDAD_ANCIANOS, deViaje("AH306MD"), 10, LocalTime.of(16, 30)),
            EnCursoDemo.enCamino(d("f0211", DONANTE_VALENTINA, 0, 3, "Higiene", "Pañales",
                    "Pañales talle G", 30, "paquetes", false, 12, null), ENTIDAD_ISLA_MACIEL, deViaje("AH307MD"), 16, LocalTime.of(11, 30)),
            EnCursoDemo.enCamino(d("f0219", DONANTE_VALENTINA, 0, 3, "Higiene", "Jabón",
                    "Jabón blanco en pan", 40, "unidades", false, 18, null), ENTIDAD_ISLA_MACIEL, deViaje("AG206MZ"), 7, LocalTime.of(15, 0)),
            EnCursoDemo.enCamino(d("f0212", DONANTE_JAVIER, 0, 4, "Mobiliario", "Mesas",
                    "Mesas plegables", 4, "unidades", true, null, null), ENTIDAD_BARRIO_MITRE, deViaje("AG207MZ"), 14, LocalTime.of(12, 30)),
            EnCursoDemo.enCamino(d("f0220", DONANTE_ANA, 0, 4, "Alimentos", "Legumbres secas",
                    "Lentejas 500 g", 40, "paquetes", false, 12, null), ENTIDAD_BARRIO_MITRE, deViaje("AH308MD"), 24, LocalTime.of(17, 30)),
            EnCursoDemo.enCamino(d("f0221", DONANTE_CAMILA, 0, 3, "Útiles escolares", "Lápices y lapiceras",
                    "Lapiceras azules", 30, "cajas", false, null, null), ENTIDAD_ESCUELA, deViaje("AH309MD"), 9, LocalTime.of(13, 30)),
            EnCursoDemo.enCamino(d("f0222", DONANTE_CAMILA, 0, 4, "Abrigo y descanso", "Frazadas",
                    "Frazadas de lana", 12, "unidades", false, null, null), ENTIDAD_HOGAR, deViaje("AG208MZ"), 15, LocalTime.of(9, 30)),
            EnCursoDemo.enCamino(d("f0223", DONANTE_MANOS_UNIDAS, 0, 3, "Alimentos", "Arroz",
                    "Arroz integral 1 kg", 30, "paquetes", false, 9, null), ENTIDAD_COMEDOR, deViaje("AG209MZ"), 11, LocalTime.of(14, 30)),
            EnCursoDemo.enCamino(d("f0224", DONANTE_MANOS_UNIDAS, 0, 4, "Mobiliario", "Mesas",
                    "Mesas de lectura", 3, "unidades", true, null, null), ENTIDAD_BIBLIOTECA, deViaje("AH310MD"), 19, LocalTime.of(16, 0)));

    private static DonacionDemo d(String sufijo, UUID donante, int mesesAtras, int diasAtras, String categoria,
                                  String subcategoria, String bien, int cantidad, String unidad, boolean usado,
                                  Integer venceEnMeses, UUID entregadaA) {
        return new DonacionDemo(id(sufijo), UUID.nameUUIDFromBytes(("carga-" + sufijo).getBytes()), donante, mesesAtras,
                diasAtras, categoria, subcategoria, bien, cantidad, unidad, usado, venceEnMeses, entregadaA);
    }

    private DatosDemo() {
    }
}
