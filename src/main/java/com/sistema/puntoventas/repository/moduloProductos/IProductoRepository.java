package com.sistema.puntoventas.repository.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.modelo.moduloProducto.TipoProducto;

import java.util.List;

/**
 * Contrato de persistencia para la entidad {@link Producto}.
 * <p>
 * Define las operaciones CRUD de productos, consultas por nombre/tipo,
 * validación de dependencias (ventas/platillos) y gestión de stock.
 * Las implementaciones deben manejar la conexión a SQLite y liberar
 * recursos (PreparedStatement, ResultSet) en un bloque finally o try-with-resources.
 * </p>
 */
public interface IProductoRepository {

    /**
     * Inserta un nuevo producto en la base de datos.
     *
     * @param producto Producto a persistir. Los campos {@code nombre}, {@code precioCompra},
     *                 {@code idCategoria}, {@code stockActual}, {@code stockMinimo},
     *                 {@code unidadMedida} y {@code tipoProducto} son obligatorios.
     * @return {@code true} si la inserción fue exitosa, {@code false} si falló.
     */
    boolean registrarProducto(Producto producto);

    /**
     * Obtiene la lista completa de productos registrados (incluye inactivos).
     *
     * @return Lista de productos. Nunca es nula; retorna lista vacía si no hay registros.
     */
    List<Producto>obtenerProductos();

    /**
     * Busca productos cuyo nombre contenga el texto proporcionado (búsqueda parcial, case-insensitive).
     *
     * @param nombre Texto a buscar en el nombre del producto.
     * @return Lista de productos que coinciden. Nunca es nula.
     */
    List<Producto>obtenerProductoPorNombre(String nombre);

    /**
     * Actualiza todos los campos de un producto existente.
     *
     * @param producto Producto con los datos actualizados. El {@code id} debe corresponder
     *                 a un registro existente.
     * @return {@code true} si se actualizó al menos 1 fila, {@code false} si no se encontró
     *         el producto o falló la operación.
     */
    boolean actualizarProducto(Producto producto);

    /**
     * Elimina permanentemente un producto de la base de datos.
     * <p>
     * No se debe llamar si el producto está asociado a ventas o platillos;
     * usar {@link #desactivarProducto(int)} en su lugar.
     * </p>
     *
     * @param id ID del producto a eliminar.
     * @return {@code true} si se eliminó el registro, {@code false} si no se encontró.
     */
    boolean eliminarProducto(int id);

    /**
     * Desactiva un producto marcándolo como inactivo (soft delete).
     * <p>
     * El producto permanece en la BD pero no aparece en búsquedas activas.
     * Se usa cuando el producto tiene dependencias de ventas o platillos.
     * </p>
     *
     * @param id ID del producto a desactivar.
     * @return {@code true} si se actualizó el estado, {@code false} si no se encontró.
     */
    boolean desactivarProducto(int id);

    /**
     * Verifica si ya existe un producto con el nombre especificado, excluyendo un ID dado.
     *
     * @param nombre Nombre a validar (se compara ignorando mayúsculas/minúsculas).
     * @param id     ID del producto a excluir. Usar 0 para validar en registro nuevo.
     * @return {@code true} si el nombre ya está registrado en otro producto.
     */
    boolean existeNombre(String nombre, int id);

    /**
     * Obtiene un producto por su identificador único.
     *
     * @param id ID del producto.
     * @return El producto encontrado, o {@code null} si no existe.
     */
    Producto obtenerProductoPorId(int id);

    /**
     * Busca productos filtrados por su tipo.
     *
     * @param tipoProducto Tipo de producto: {@code DIRECTO}, {@code PLATILLO} o {@code SOLO_INVENTARIO}.
     * @return Lista de productos del tipo especificado. Nunca es nula.
     */
    List<Producto> buscarPorTipoProducto(TipoProducto tipoProducto);

    /**
     * Verifica si un producto está asociado a ventas o platillos.
     * <p>
     * Consulta las tablas {@code detalle_venta} y {@code detalle_platillo}
     * para determinar si el producto tiene dependencias.
     * </p>
     *
     * @param id ID del producto a verificar.
     * @return {@code true} si el producto tiene al menos una asociación.
     */
    boolean estaAsociadoVentaOPlatillo(int id);

    /**
     * Obtiene el stock actual de un producto.
     *
     * @param id ID del producto.
     * @return Cantidad en stock. Retorna 0 si el producto no existe.
     */
    int obtenerStockActual(int id);
}
