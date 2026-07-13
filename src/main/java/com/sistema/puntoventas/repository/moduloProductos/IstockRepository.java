package com.sistema.puntoventas.repository.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.Producto;

import java.util.List;

/**
 * Contrato de persistencia para consultas de stock de productos.
 * <p>
 * Define operaciones de solo lectura para obtener productos con stock crítico
 * y el stock actual de un producto específico. Las implementaciones deben
 * manejar la conexión a SQLite y liberar recursos adecuadamente.
 * </p>
 */
public interface IstockRepository {

    /**
     * Obtiene la lista de productos cuyo stock actual es igual o menor al stock mínimo configurado.
     *
     * @return Lista de productos en estado crítico. Retorna {@code null} si ocurre un error.
     */
    List<Producto> obtenerStockCritico();

    /**
     * Obtiene los nombres de los productos con stock por debajo del mínimo.
     *
     * @return Lista de nombres de productos en estado crítico.
     */
    List<String> obtenerNombreStockCritico();

    /**
     * Obtiene el stock actual de un producto específico.
     *
     * @param id ID del producto.
     * @return Cantidad en stock. Retorna 0 si el producto no existe.
     */
    int obtenerStockActual(int id);
}
