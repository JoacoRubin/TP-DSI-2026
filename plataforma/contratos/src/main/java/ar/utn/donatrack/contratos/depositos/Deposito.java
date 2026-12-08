package ar.utn.donatrack.contratos.depositos;

import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Depósitos de UTN Solidaria: las dos sedes de la UTN FRBA donde se reciben donaciones y desde donde salen
 * los camiones. Es un catálogo cerrado y compartido: Donaciones registra en cuál entró cada bien y Logística
 * planifica las rutas desde ese mismo punto.
 */
public enum Deposito {

    MEDRANO("Medrano 951", "Av. Medrano 951", "Almagro", -34.5986, -58.4202),
    MOZART("Campus Mozart 2300", "Mozart 2300", "Villa Lugano", -34.6596, -58.4680);

    /** Sede donde funcionó el único depósito hasta que se sumó el Campus. */
    public static final Deposito HISTORICO = MEDRANO;

    private final String nombre;
    private final String direccion;
    private final String barrio;
    private final double latitud;
    private final double longitud;

    Deposito(String nombre, String direccion, String barrio, double latitud, double longitud) {
        this.nombre = nombre;
        this.direccion = direccion;
        this.barrio = barrio;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    /** Lo guardado (o enviado) antes de que existieran dos depósitos llega sin el dato: era de Medrano. */
    public static Deposito oHistorico(Deposito deposito) {
        return deposito == null ? HISTORICO : deposito;
    }

    /** Lee el código que llega de un formulario o de otro servicio; vacío equivale al depósito histórico. */
    public static Deposito desde(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return HISTORICO;
        }
        String normalizado = codigo.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(values()).filter(d -> d.name().equals(normalizado)).findFirst()
                .orElseThrow(() -> new ReglaDeNegocioException("Depósito inexistente: " + codigo.trim() + ". Opciones: "
                        + Arrays.stream(values()).map(Deposito::nombre).collect(Collectors.joining(", "))));
    }

    public String nombre() { return nombre; }
    public String direccion() { return direccion; }
    public String barrio() { return barrio; }
    public double latitud() { return latitud; }
    public double longitud() { return longitud; }
}
