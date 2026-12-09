package ar.utn.donatrack.donaciones.donantes.domain;

import ar.utn.donatrack.contratos.errores.ReglaDeNegocioException;

public record Documento(TipoDocumento tipo, String numero) {

    /**
     * Documento que ingresa ahora (alta, importación): además del formato exige que el dígito verificador de un
     * CUIT/CUIL cierre. El constructor sólo valida el formato, para seguir leyendo lo registrado antes de esta regla.
     */
    public static Documento ingresado(TipoDocumento tipo, String numero) {
        Documento d = new Documento(tipo, numero);
        if ((tipo == TipoDocumento.CUIT || tipo == TipoDocumento.CUIL) && !digitoVerificadorCierra(d.numero)) {
            throw new ReglaDeNegocioException("El " + tipo + " " + numero.trim()
                    + " no es válido: el dígito verificador no corresponde. Revisá que esté bien escrito.");
        }
        return d;
    }

    /** Módulo 11 con pesos 5432765432; resto 11 → 0 y resto 10 → 9. */
    private static boolean digitoVerificadorCierra(String once) {
        int[] pesos = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};
        int suma = 0;
        for (int i = 0; i < pesos.length; i++) {
            suma += (once.charAt(i) - '0') * pesos[i];
        }
        int digito = 11 - suma % 11;
        digito = digito == 11 ? 0 : digito == 10 ? 9 : digito;
        return digito == once.charAt(10) - '0';
    }

    public Documento {
        if (tipo == null || numero == null || numero.isBlank()) {
            throw new ReglaDeNegocioException("El documento requiere tipo y número");
        }
        String ingresado = numero.trim();
        if (tipo != TipoDocumento.PASAPORTE) {
            // Sólo se quitan separadores habituales (12.345.678, 30-12345678-9): una letra NO se descarta en
            // silencio ("1234abc5678" no puede convertirse en el DNI válido 12345678).
            numero = ingresado.matches("[0-9.\\-\\s]+") ? ingresado.replaceAll("[^0-9]", "") : "";
        } else {
            numero = ingresado.toUpperCase();
        }
        boolean valido = switch (tipo) {
            case DNI, LE, LC -> numero.matches("\\d{6,9}");
            case CUIT, CUIL -> numero.matches("\\d{11}");
            case PASAPORTE -> numero.matches("[A-Z0-9]{5,15}");
        };
        if (!valido) {
            throw new ReglaDeNegocioException("Número de " + tipo + " inválido: " + ingresado); // lo que escribió la persona
        }
    }
}
