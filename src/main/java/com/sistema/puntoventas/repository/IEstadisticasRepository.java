package com.sistema.puntoventas.repository;

import com.sistema.puntoventas.modelo.EvaluarPrediccionDTO;
import com.sistema.puntoventas.modelo.RankingVendedoresDTO;
import com.sistema.puntoventas.modelo.moduloProducto.MetricasDTO;
import com.sistema.puntoventas.modelo.moduloProducto.RankingProductosDTO;
import com.sistema.puntoventas.modelo.moduloProducto.Producto;

import java.util.List;
import java.util.Map;

/**
 * Contrato de persistencia para estadísticas, reportes y datos para IA.
 * <p>
 * Define las operaciones para obtener métricas financieras (ingresos, pérdidas),
/// rankings de productos y vendedores, preparación de datos para Prophet,
/// evaluación de predicciones y consulta de actividades recientes.
/// Las implementaciones deben manejar la conexión a SQLite y liberar recursos
/// en un bloque finally o try-with-resources.
 * </p>
 */
public interface IEstadisticasRepository {

    /**
     * Calcula la suma total de ingresos (ventas) para un periodo específico.
     *
     * @param periodo Periodo a consultar (formato según la consulta SQL interna).
     * @return Suma total de ingresos. Retorna 0.0 si no hay datos.
     */
    double obtenerIngresosTotales(String periodo);

    /**
     * Obtiene el ranking de productos más vendidos por cantidad total.
     *
     * @param limite Cantidad máxima de productos a retornar.
     * @return Lista de DTOs con nombre del producto y cantidad vendida.
     */
    List<RankingProductosDTO>obtenerRankingProductos(int limite);

    /**
     * Cuenta la cantidad de ventas realizadas por un usuario específico.
     *
     * @param idUsuario ID del usuario.
     * @return Cantidad de ventas. Retorna 0 si el usuario no tiene ventas.
     */
    int obtenerVentasUsuario(int idUsuario);

    /**
     * Exporta los datos de ventas a un CSV para el modelo predictivo de Prophet.
     *
     * @return Cantidad de días de historial exportados.
     */
    int prepararDatosParaIA();

    /**
     * Exporta los datos de stock a un CSV para el modelo predictivo de Prophet.
     *
     * @return Cantidad de días de historial exportados.
     */
    int prepararDatosStockParaIA();

    /**
     * Calcula la suma total de pérdidas (mermas) para un periodo específico.
     *
     * @param periodo Periodo a consultar.
     * @return Suma total de pérdidas. Retorna 0.0 si no hay datos.
     */
    double obtenerPerdidasTotales(String periodo);

    /**
     * Obtiene el ranking de vendedores con más ventas por cantidad total.
     *
     * @param limite Cantidad máxima de vendedores a retornar.
     * @return Lista de DTOs con nombre del vendedor y cantidad de ventas.
     */
    List<RankingVendedoresDTO> obtenerRankingVendedores(int limite);

    /**
     * Obtiene las últimas actividades del sistema (ventas, inventario, etc.).
     *
     * @param limite Cantidad máxima de actividades a retornar.
     * @return Lista de descripciones de actividades ordenadas por fecha descendente.
     */
    List<String> obtenerUltimasActividades(int limite);

    /**
     * Obtiene múltiples productos por sus IDs en una sola consulta batch.
     * <p>
     * Optimización para evitar consultas N+1 al construir predicciones de stock.
     * </p>
     *
     * @param ids Lista de IDs de productos a buscar.
     * @return Mapa donde la clave es el ID del producto y el valor es el objeto {@link Producto}.
     *         No contiene entradas para IDs que no existen.
     */
    Map<Integer, Producto> obtenerProductosPorIds(List<Integer> ids);

    /**
     * Guarda las predicciones de stock en la tabla {@code historial_predicciones}
     * y retorna el historial para evaluar la precisión del modelo.
     *
     * @return Lista de DTOs con las predicciones guardadas y sus precisiones calculadas.
     */
    List<EvaluarPrediccionDTO> guardarPrediccion();

    MetricasDTO obtenerMetricasGenerales();
}
