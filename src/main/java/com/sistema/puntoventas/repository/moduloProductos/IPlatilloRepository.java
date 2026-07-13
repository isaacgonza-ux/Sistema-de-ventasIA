package com.sistema.puntoventas.repository.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.Platillo;

import java.util.List;

/**
 * Contrato de persistencia para la entidad {@link Platillo}.
 * <p>
 * Define las operaciones CRUD de platillos, consultas con receta completa,
 * validación de dependencias (ventas), gestión de fabricados y búsqueda por nombre.
 * Las implementaciones deben manejar la conexión a SQLite y liberar recursos
 * en un bloque finally o try-with-resources.
 * </p>
 */
public interface IPlatilloRepository {

    /**
     * Inserta un nuevo platillo en la base de datos.
     *
     * @param platillo Platillo a persistir. Los campos {@code nombre}, {@code precio},
     *                 {@code idCategoria} y {@code tipoProducto} son obligatorios.
     * @return {@code true} si la inserción fue exitosa, {@code false} si falló.
     */
    boolean registrarPlatillo(Platillo platillo);

    /**
     * Obtiene la lista completa de platillos registrados (incluye inactivos).
     *
     * @return Lista de platillos. Nunca es nula; retorna lista vacía si no hay registros.
     */
    List<Platillo> obtenerPlatillos();

    /**
     * Busca platillos cuyo nombre contenga el texto proporcionado (búsqueda parcial, case-insensitive).
     *
     * @param nombre Texto a buscar en el nombre del platillo.
     * @return Lista de platillos que coinciden. Nunca es nula.
     */
    List<Platillo> obtenerPlatilloPorNombre(String nombre);

    /**
     * Actualiza todos los campos de un platillo existente.
     *
     * @param platillo Platillo con los datos actualizados. El {@code id} debe corresponder
     *                 a un registro existente.
     * @return {@code true} si se actualizó al menos 1 fila, {@code false} si no se encontró.
     */
    boolean actualizarPlatillo(Platillo platillo);

    /**
     * Elimina permanentemente un platillo de la base de datos.
     * <p>
     * No se debe llamar si el platillo está asociado a ventas;
     * usar {@link #desactivarPlatillo(int)} en su lugar.
     * </p>
     *
     * @param id ID del platillo a eliminar.
     * @return {@code true} si se eliminó el registro, {@code false} si no se encontró.
     */
    boolean eliminarPlatillo(int id);

    /**
     * Desactiva un platillo marcándolo como inactivo (soft delete).
     * <p>
     * El platillo permanece en la BD pero no aparece en búsquedas activas.
     * Se usa cuando el platillo tiene dependencias de ventas.
     * </p>
     *
     * @param id ID del platillo a desactivar.
     * @return {@code true} si se actualizó el estado, {@code false} si no se encontró.
     */
    boolean desactivarPlatillo(int id);

    /**
     * Verifica si ya existe un platillo con el nombre especificado, excluyendo un ID dado.
     *
     * @param nombre Nombre a validar (se compara ignorando mayúsculas/minúsculas).
     * @param id     ID del platillo a excluir. Usar 0 para validar en registro nuevo.
     * @return {@code true} si el nombre ya está registrado en otro platillo.
     */
    boolean existeNombre(String nombre, int id);

    /**
     * Obtiene un platillo por su identificador único.
     *
     * @param id ID del platillo.
     * @return El platillo encontrado, o {@code null} si no existe.
     */
    Platillo obtenerPlatilloPorId(int id);

    /**
     * Verifica si un platillo está asociado a ventas.
     *
     * @param id ID del platillo a verificar.
     * @return {@code true} si el platillo tiene al menos una venta asociada.
     */
    boolean estaAsociadoVenta(int id);

    /**
     * Obtiene la lista de platillos activos con su receta completa (ingredientes detallados).
     * <p>
     * Cada {@link Platillo} en la lista incluye su lista de {@code DetallePlatillo}
     * con los objetos {@code Producto} ingrediente cargados (unidad de medida, stock, etc.).
     * </p>
     *
     * @return Lista de platillos con receta completa. Nunca es nula.
     */
    List<Platillo> obtenerPlatillosConRecetaCompleta();

    /**
     * Actualiza la cantidad de unidades fabricadas de un platillo.
     *
     * @param idPlatillo ID del platillo.
     * @param fabricados Nueva cantidad de unidades fabricadas.
     * @return {@code true} si se actualizó el registro, {@code false} si no se encontró.
     */
    boolean actualizarFabricados(int idPlatillo, int fabricados);
}
