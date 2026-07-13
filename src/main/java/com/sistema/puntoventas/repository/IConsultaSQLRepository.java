package com.sistema.puntoventas.repository;

import com.sistema.puntoventas.modelo.ResultadoConsulta;

/**
 * Contrato de persistencia para ejecución de consultas SQL de solo lectura.
 * <p>
 * Define la operación para ejecutar sentencias SELECT generadas por el
/// subsistema de IA SQL. Las implementaciones deben validar que el SQL
/// sea seguro (solo SELECT) antes de ejecutarlo.
 * </p>
 */
public interface IConsultaSQLRepository {

    /**
     * Ejecuta una sentencia SELECT en la base de datos y retorna los resultados.
     *
     * @param sql Sentencia SQL a ejecutar. Debe ser un SELECT válido.
     * @return Objeto {@link ResultadoConsulta} con las columnas, filas y el SQL ejecutado.
     *         Las columnas son los nombres de las columnas del resultado.
     *         Las filas son listas de objetos con los valores de cada columna.
     */
    ResultadoConsulta ejecutarSelect(String sql);
}
