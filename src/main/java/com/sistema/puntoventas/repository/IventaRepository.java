package com.sistema.puntoventas.repository;

import java.util.List;
import java.util.Observable;

import com.sistema.puntoventas.modelo.venta;

import javafx.collections.ObservableList;

/**
 * Contrato de persistencia para la entidad {@link venta}.
 * <p>
 * Define las operaciones de registro de ventas (individuales y batch),
 * consulta por ID/fecha, actualización y anulación/activación.
 * Las implementaciones deben manejar la conexión a SQLite y liberar
 * recursos en un bloque finally o try-with-resources.
 * </p>
 */
public interface IventaRepository {

    /**
     * Registra una venta completa con sus detalles (productos y platillos).
     * <p>
     * La operación debe ser atómica: si falla la inserción de detalles,
     * se debe deshacer la inserción de la venta.
     * </p>
     *
     * @param venta     Venta a registrar. Los campos {@code fechaHora}, {@code totalVenta}
     *                  y {@code idUsuario} son obligatorios.
     * @param idProducto Lista de IDs de productos vendidos. Puede ser vacía.
     * @param idPlatillo Lista de IDs de platillos vendidos. Puede ser vacía.
     * @return {@code true} si la inserción fue exitosa, {@code false} si falló.
     */
    public Boolean registrarVentaCompleta(venta venta, List<Integer> idProducto, List<Integer> idPlatillo);

    /**
     * Actualiza los datos de una venta existente.
     *
     * @param venta Venta con los datos actualizados. El {@code idVenta} debe corresponder
     *              a un registro existente.
     * @return {@code true} si se actualizó al menos 1 fila, {@code false} si no se encontró.
     */
    public boolean actualizarVenta(venta venta);

    /**
     * Obtiene una venta por su identificador único.
     *
     * @param id ID de la venta.
     * @return La venta encontrada, o {@code null} si no existe.
     */
    public venta obtenerVentaPorId(int id);

    /**
     * Obtiene la lista completa de ventas registradas.
     *
     * @return Lista de ventas. Nunca es nula; retorna lista vacía si no hay registros.
     */
    public List<venta> obtenerVentas();

    /**
     * Anula una venta marcándola como inactiva (soft delete).
     * <p>
     * La venta permanece en la BD pero se considera anulada para efectos de reportes.
     * </p>
     *
     * @param id ID de la venta a anular.
     */
    public void anularVenta(int id);

    /**
     * Reactiva una venta previamente anulada.
     *
     * @param id ID de la venta a activar.
     */
    public void activarVenta(int id);

    /**
     * Obtiene todas las fechas únicas de ventas registradas (sin hora).
     *
     * @return Lista de fechas en formato "yyyy-MM-dd HH:mm:ss".
     */
    public List<String> obtenerTodasLasFechas();
}
