package com.sistema.puntoventas.util;

/**
 * Utilidad para calcular descuentos de stock de ingredientes medidos en gramos o mililitros.
 * <p>
 * Resuelve el problema de "rollover multi-paquete": cuando la cantidad requerida supera
 * la capacidad del paquete abierto, calcula cuántos paquetes adicionales se deben abrir
 * y el remanente en el nuevo paquete abierto.
 * </p>
 * <p>
 * Modelo de datos:
 * </p>
 * <ul>
 *   <li>{@code cantidad} — gramos restantes en el paquete abierto</li>
 *   <li>{@code stockActual} — total de paquetes (incluyendo el abierto)</li>
 *   <li>{@code capacidadPaquete} — capacidad en gramos de un paquete cerrado</li>
 * </ul>
 * Fórmula de stock total: {@code cantidad + (stockActual - 1) * capacidadPaquete}
 */
public class DescuentoStockUtil {

    /**
     * Resultado del cálculo de descuento para un ingrediente en gramos/mililitros.
     */
    public static class ResultadoDescuento {
        private final int cambioStock;
        private final double cambioCantidad;
        private final boolean exitoso;

        public ResultadoDescuento(int cambioStock, double cambioCantidad, boolean exitoso) {
            this.cambioStock = cambioStock;
            this.cambioCantidad = cambioCantidad;
            this.exitoso = exitoso;
        }

        public int getCambioStock() { return cambioStock; }
        public double getCambioCantidad() { return cambioCantidad; }
        public boolean isExitoso() { return exitoso; }
    }

    /**
     * Calcula los deltas de stockActual y cantidad tras descontar una cantidad de gramos.
     * <p>
     * Si el paquete abierto tiene suficiente, solo reduce {@code cantidad}.
     * Si no, cierra el paquete abierto, abre los necesarios y deja el remanente
     * en el último paquete.
     * </p>
     *
     * @param cantidadActual   Gramos restantes en el paquete abierto.
     * @param stockActual      Total de paquetes (incluyendo el abierto).
     * @param capacidadPaquete Capacidad en gramos de un paquete.
     * @param cantidadRequerida Gramos a descontar.
     * @return Resultado con los deltas a aplicar. {@code exitoso = false} si no hay stock suficiente.
     */
    public static ResultadoDescuento calcularDescuentoGramos(
            double cantidadActual, int stockActual, double capacidadPaquete, double cantidadRequerida) {

        if (capacidadPaquete <= 0) {
            return new ResultadoDescuento(0, 0, false);
        }

        double totalGramos;
        if (stockActual <= 0) {
            totalGramos = cantidadActual;
        } else {
            totalGramos = cantidadActual + (stockActual - 1) * capacidadPaquete;
        }

        double totalNuevo = totalGramos - cantidadRequerida;

        if (totalNuevo < 0) {
            return new ResultadoDescuento(0, 0, false);
        }

        int nuevoStockActual;
        double nuevoCantidad;

        if (totalNuevo == 0) {
            nuevoStockActual = 0;
            nuevoCantidad = 0;
        } else {
            double residuo = totalNuevo % capacidadPaquete;
            if (residuo > 0) {
                nuevoStockActual = (int) (totalNuevo / capacidadPaquete) + 1;
                nuevoCantidad = residuo;
            } else {
                nuevoStockActual = (int) (totalNuevo / capacidadPaquete);
                nuevoCantidad = capacidadPaquete;
            }
        }

        return new ResultadoDescuento(
                nuevoStockActual - stockActual,
                nuevoCantidad - cantidadActual,
                true
        );
    }
}
