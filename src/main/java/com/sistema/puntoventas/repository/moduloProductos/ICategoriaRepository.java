package com.sistema.puntoventas.repository.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.Categoria;

import java.util.List;

/**
 * Contrato de persistencia para la entidad {@link Categoria}.
 * <p>
 * Define las operaciones CRUD de categorías y validación de dependencias
 * con productos. Las implementaciones deben manejar la conexión a SQLite
 * y liberar recursos en un bloque finally o try-with-resources.
 * </p>
 */
public interface ICategoriaRepository {

    /**
     * Inserta una nueva categoría en la base de datos.
     *
     * @param categoria Categoría a persistir. El campo {@code nombreCategoria} es obligatorio
     *                  y debe ser único.
     * @return {@code true} si la inserción fue exitosa, {@code false} si falló.
     */
    boolean registrarCategoria(Categoria categoria);

    /**
     * Verifica si existe una categoría con el nombre especificado.
     *
     * @param nombre Nombre de la categoría a buscar (se compara ignorando mayúsculas/minúsculas).
     * @return {@code true} si el nombre ya está registrado.
     */
    boolean existeCategoria(String nombre);

    /**
     * Actualiza los datos de una categoría existente.
     *
     * @param categoria Categoría con los datos actualizados. El {@code id} debe corresponder
     *                  a un registro existente.
     * @return {@code true} si se actualizó al menos 1 fila, {@code false} si no se encontró.
     */
    boolean actualizarCategoria(Categoria categoria);

    /**
     * Elimina permanentemente una categoría de la base de datos.
     * <p>
     * No se debe llamar si la categoría tiene productos o platillos asociados.
     * Verificar primero con {@link #tieneProductosAsociados(int)}.
     * </p>
     *
     * @param id ID de la categoría a eliminar.
     * @return {@code true} si se eliminó el registro, {@code false} si no se encontró
     *         o tiene dependencias.
     */
    boolean eliminarCategoria(int id);

    /**
     * Obtiene la lista completa de categorías registradas.
     *
     * @return Lista de categorías. Nunca es nula; retorna lista vacía si no hay registros.
     */
    List<Categoria> obtenerCategorias();

    /**
     * Verifica si una categoría tiene productos o platillos asociados.
     *
     * @param id ID de la categoría a verificar.
     * @return {@code true} si la categoría tiene al menos un producto o platillo asociado.
     */
    boolean tieneProductosAsociados(int id);
}
