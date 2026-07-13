package com.sistema.puntoventas.repository;

import com.sistema.puntoventas.modelo.MovimientoInventario;
import java.util.List;

/**
 * Contrato de persistencia para movimientos de inventario.
 * <p>
 * Define las operaciones de registro de movimientos (entradas, salidas, mermas, ajustes),
 * actualización de stock físico, generación de alertas y consulta de historial.
 * Las implementaciones deben manejar la conexión a SQLite y liberar recursos
 * en un bloque finally o try-with-resources.
 * </p>
 */
public interface IMovimientoRepository {

    /**
     * Registra un movimiento de inventario en el historial ({@code historial_inventario}).
     *
     * @param movimiento Movimiento a registrar. Los campos {@code idProducto},
     *                   {@code tipoMovimiento}, {@code cantidad}, {@code motivo}
     *                   e {@code idUsuario} son obligatorios.
     * @return {@code true} si la inserción fue exitosa, {@code false} si falló.
     */
    boolean registrarMovimiento(MovimientoInventario movimiento);

    /**
     * Actualiza el stock físico de un producto sumando la cantidad indicada.
     * <p>
     * La cantidad puede ser negativa para restar stock (salidas, mermas, ajustes)
     * o positiva para sumar stock (entradas).
     * </p>
     *
     * @param idProducto ID del producto a actualizar.
     * @param cantidad   Cantidad a sumar (positiva) o restar (negativa) del stock actual.
     * @return {@code true} si se actualizó el registro, {@code false} si no se encontró
     *         el producto o la operación falló.
     */
    boolean actualizarStockFisico(int idProducto, int cantidad); // Ojo: cantidad puede ser negativa para restar

    /**
     * Verifica todos los productos y genera alertas si alguno tiene stock por debajo del mínimo.
     */
    void generarAlertaStock(); // o verificarProductosCriticos()

    /**
     * Obtiene el historial de movimientos de un producto específico.
     *
     * @param idProducto ID del producto.
     * @return Lista de movimientos ordenados por fecha. Nunca es nula.
     */
    List<MovimientoInventario> listarMovimientosPorProducto(int idProducto);

    /**
     * Obtiene los últimos movimientos de inventario registrados en el sistema.
     *
     * @return Lista de movimientos más recientes. Nunca es nula.
     */
    List<MovimientoInventario> obtenerUltimosMovimientos();
}
