package com.sistema.puntoventas.util;

/**
 * Utilidad de formato para valores monetarios con separadores de miles chilenos.
 * <p>
 * Formato chileno: punto como separador de miles, coma para decimales.
 * Ejemplos: 3.000 | 10.000 | 3.000.000 | 1.500,50
 * </p>
 */
public class FormatUtil {

    /**
     * Formatea un valor numérico como moneda sin decimales.
     * <p>Ejemplos: 3000 → "3.000" | 1000000 → "1.000.000" | 0 → "0"</p>
     *
     * @param valor Valor numérico a formatear.
     * @return String con separador de miles por punto.
     */
    public static String formatoMoneda(double valor) {
        long redondeado = Math.round(valor);
        return String.format("%,d", redondeado).replace(",", ".");
    }
}
