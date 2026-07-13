package com.sistema.puntoventas.repository;

import com.sistema.puntoventas.modelo.Usuario;

import java.util.List;

/**
 * Contrato de persistencia para la entidad {@link Usuario}.
 * <p>
 * Define las operaciones CRUD de usuarios, autenticación, validación por RUT
 * y gestión de estado (activo/inactivo). Las implementaciones deben manejar
 * la conexión a SQLite y liberar recursos en un bloque finally o try-with-resources.
 * </p>
 */
public interface IUsuarioRepository {

    /**
     * Inserta un nuevo usuario en la base de datos.
     * <p>
     * El campo {@code rut} debe ser único en el sistema. La contraseña
     * debe venir encriptada (SHA-256) antes de ser almacenada.
     * </p>
     *
     * @param usuario Usuario a persistir. Los campos {@code nombre}, {@code apellido},
     *                {@code rut}, {@code password} y {@code rol} son obligatorios.
     * @return {@code true} si la inserción fue exitosa, {@code false} si falló.
     */
    boolean registrarUsuario (Usuario Usuario );

    /**
     * Obtiene la lista completa de usuarios registrados.
     *
     * @return Lista de usuarios. Nunca es nula; retorna lista vacía si no hay registros.
     */
    List<Usuario>obtenerUsuarios();

    /**
     * Obtiene un usuario por su RUT.
     *
     * @param rut RUT del usuario a buscar (formato chileno: 12345678-9).
     * @return El usuario encontrado, o {@code null} si no existe.
     */
    Usuario obtenerUsuarioPorRut (String rut );

    /**
     * Obtiene un usuario por su identificador único.
     *
     * @param id ID del usuario.
     * @return El usuario encontrado, o {@code null} si no existe.
     */
    Usuario obtenerUsuarioPorId(int id);

    /**
     * Autentica un usuario verificando RUT y contraseña hasheada.
     *
     * @param rut        RUT del usuario.
     * @param contraseña Contraseña ya hasheada con SHA-256.
     * @return El usuario autenticado si las credenciales son correctas, o {@code null} si falla.
     */
    Usuario iniciarSesion (String rut, String contraseña);

    /**
     * Elimina permanentemente un usuario de la base de datos.
     *
     * @param rut RUT del usuario a eliminar.
     * @return El usuario eliminado si la operación fue exitosa, o {@code null} si no existe.
     */
    Usuario eliminarUsuario(String rut);

    /**
     * Actualiza todos los campos de un usuario existente.
     *
     * @param usuario Usuario con los datos actualizados. El {@code id} debe corresponder
     *                a un registro existente.
     * @return {@code true} si se actualizó al menos 1 fila, {@code false} si no se encontró.
     */
    boolean actualizarUsuario(Usuario usuario);

    /**
     * Desactiva un usuario marcándolo como inactivo (soft delete).
     * <p>
     * Un usuario desactivado no puede iniciar sesión pero mantiene su historial de ventas.
     * </p>
     *
     * @param id ID del usuario a desactivar.
     * @return {@code true} si se actualizó el estado, {@code false} si no se encontró.
     */
    boolean desactivarUsuario(int id);
}
