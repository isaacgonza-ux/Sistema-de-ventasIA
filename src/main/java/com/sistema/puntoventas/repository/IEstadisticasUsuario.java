package com.sistema.puntoventas.repository;

import com.sistema.puntoventas.modelo.EstadisticasUsuario;

/**
 * Contrato de persistencia para estadísticas individuales de usuario.
 * <p>
 * Define la operación para obtener métricas de ventas de un usuario específico,
/// como total de ventas, monto total vendido, ticket promedio, etc.
/// Las implementaciones deben manejar la conexión a SQLite y liberar recursos
/// en un bloque finally o try-with-resources.
 * </p>
 */
public interface IEstadisticasUsuario {

    /**
     * Obtiene las estadísticas de ventas de un usuario específico.
     *
     * @param idUsuario ID del usuario.
     * @return Objeto {@link EstadisticasUsuario} con las métricas del usuario.
     *         Retorna {@code null} si el usuario no tiene ventas registradas.
     */
    EstadisticasUsuario obtenerVentasUsuario(int idUsuario);
}
