package com.sistema.puntoventas.repository;

import java.util.List;

import com.sistema.puntoventas.modelo.detalleVenta;
import com.sistema.puntoventas.modelo.venta;
import com.sistema.puntoventas.modelo.ventaAplicacion;

/**
 * Contrato de persistencia para detalles de venta y consultas de ventas completas.
 * <p>
 * Define las operaciones para obtener detalles de venta por ID, información
 * combinada de venta+detalle, y consultas de todas las ventas o filtradas por fecha.
 * Las implementaciones deben manejar la conexión a SQLite y liberar recursos
 * en un bloque finally o try-with-resources.
 * </p>
 */
public interface IDetalleVenta {

    /**
     * Obtiene los detalles de venta (productos/platillos) asociados a una venta específica.
     *
     * @param id ID de la venta ({@code idVenta}).
     * @return Lista de detalles de venta. Nunca es nula; retorna lista vacía si no hay detalles.
     */
    public List<detalleVenta> obtenerDetalleVentasporIdVenta(int id);

    /**
     * Obtiene información descriptiva de los detalles de una venta.
     *
     * @param id ID del detalle de venta ({@code idDetalle}).
     * @return Lista de strings con información descriptiva de cada ítem.
     */
    public List<String> obtenerInfoVentaDetalle(int id); //idDetalleVenta

    /**
     * Obtiene todas las ventas con sus detalles (productos y platillos) para visualización.
     * <p>
     * Cada {@link ventaAplicacion} contiene la venta, sus productos y platillos asociados.
     * </p>
     *
     * @return Lista de ventas completas. Nunca es nula; retorna lista vacía si no hay registros.
     */
    public List<ventaAplicacion> obtenerTodasLasVentas();

    /**
     * Obtiene las ventas filtradas por fecha específica.
     * <p>
     * El parámetro fecha debe incluir comodines {@code %} para el LIKE de SQL
     * (ej: {@code "2025-04-01%"}).
     * </p>
     *
     * @param fecha Patrón de fecha para filtrar (con comodines SQL LIKE).
     * @return Lista de ventas de la fecha especificada. Nunca es nula.
     */
    public List<ventaAplicacion> obtenerTodasLasVentasporFecha(String fecha);
}
