package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.*;
import com.sistema.puntoventas.modelo.moduloProducto.RankingProductosDTO;
import com.sistema.puntoventas.repository.IEstadisticasRepository;
import com.sistema.puntoventas.repository.IGastoRepository;
import com.sistema.puntoventas.repository.moduloProductos.IProductoRepository;
import com.sistema.puntoventas.repository.impl.AuditoriaRepositoryImpl;
import com.sistema.puntoventas.repository.impl.GastoRepositoryImpl;
import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.modelo.moduloProducto.MetricasDTO;
import com.sistema.puntoventas.util.IAManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Servicio de estadísticas, reportes y predicción de stock con inteligencia artificial.
 * <p>
 * Proporciona métricas financieras (ingresos, pérdidas, balance), rankings de productos
 * y vendedores, actividad reciente del sistema, y ejecuta modelos de predicción
/// Prophet para el análisis de demanda y stock.
 * </p>
 */
public class EstadisticaService {

    private final IEstadisticasRepository estadisticasRepository;
    private final IGastoRepository gastoRepository;
    private final IProductoRepository productoRepository;
    private final AuditoriaRepositoryImpl auditoriaRepository;

    /**
     * Inicializa el servicio con los repositorios necesarios.
     *
     * @param estadisticasRepository Repositorio de estadísticas y métricas.
     * @param productoRepository     Repositorio de productos.
     */
    public EstadisticaService(IEstadisticasRepository estadisticasRepository, IProductoRepository productoRepository) {
        this.estadisticasRepository = estadisticasRepository;
        this.productoRepository = productoRepository;
        this.auditoriaRepository = new AuditoriaRepositoryImpl();
        this.gastoRepository = new GastoRepositoryImpl();
    }

    /**
     * Obtiene el total de ingresos del sistema para un periodo específico.
     *
     * @param periodo Periodo a consultar (formato según la consulta SQL).
     * @return Suma total de ingresos.
     */
    public double obtenerIngresosTotales(String periodo) {
        return estadisticasRepository.obtenerIngresosTotales(periodo);
    }

    public MetricasDTO obtenerMetricasGenerales() {
        return estadisticasRepository.obtenerMetricasGenerales();
    }

    /**
     * Obtiene el ranking de productos más vendidos, ordenados de mayor a menor.
     *
     * @param limite Cantidad máxima de productos a retornar (máximo 50).
     * @return Lista de productos rankeados por cantidad vendida.
     */
    public List<RankingProductosDTO> obtenerRankingProductos(int limite){
        if(limite <= 0){
            System.err.println("El límite debe ser mayor cero");
            return new ArrayList<>();
        }

        if(limite > 50){
            limite = 50; //ponemos limite para no colapsar la memoria
        }

        return estadisticasRepository.obtenerRankingProductos(limite);
    }

    /**
     * Obtiene el total de pérdidas (mermas) del sistema para un periodo específico.
     *
     * @param periodo Periodo a consultar.
     * @return Suma total de pérdidas. Retorna 0.0 si no hay pérdidas registradas.
     */
    public double obtenerPerdidasTotales(String periodo){

        if(estadisticasRepository.obtenerPerdidasTotales(periodo) == 0){
            System.out.println("No se han registrado pérdidas en el periodo " + periodo);
        }

        if(estadisticasRepository.obtenerPerdidasTotales(periodo) < 0){
            System.err.println("Error: Las pérdidas no pueden ser negativas. Revisa los datos.");
        }


        return estadisticasRepository.obtenerPerdidasTotales(periodo);
    }

    /**
     * Calcula el balance financiero (ingresos - pérdidas - gastos) para un periodo específico.
     *
     * @param periodo Periodo a consultar. Si es nulo o vacío, retorna un balance en ceros.
     * @return DTO con el periodo, ingresos, pérdidas, gastos y utilidad neta.
     */
    public BalanceFinancieroDTO obtenerBalance(String periodo){
        if(periodo == null || periodo.trim().isEmpty()){
            return new BalanceFinancieroDTO(periodo, 0.0, 0.0, 0.0, 0.0);
        }

       double perdida = estadisticasRepository.obtenerPerdidasTotales(periodo);
       double ingreso = estadisticasRepository.obtenerIngresosTotales(periodo);
       double gastos = gastoRepository.obtenerTotalGastos(periodo);
       double balance = ingreso - perdida - gastos;

        return new BalanceFinancieroDTO(periodo, ingreso, perdida, gastos, balance);
    }

    /**
     * Obtiene el balance financiero de los últimos N meses.
     *
     * @param meses Cantidad de meses a consultar (máximo 12).
     * @return Lista de balances ordenada por periodo ascendente (más antiguo primero).
     */
    public List<BalanceFinancieroDTO> obtenerBalanceMensual(int meses) {
        if (meses <= 0) meses = 6;
        if (meses > 12) meses = 12;

        List<BalanceFinancieroDTO> balances = new ArrayList<>();
        LocalDate hoy = LocalDate.now();

        for (int i = meses - 1; i >= 0; i--) {
            LocalDate mes = hoy.minusMonths(i);
            String periodo = mes.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            balances.add(obtenerBalance(periodo));
        }

        return balances;
    }

    /**
     * Obtiene la cantidad de ventas realizadas por un usuario específico.
     *
     * @param id ID del usuario. Debe ser mayor a 0.
     * @return Cantidad de ventas del usuario. Retorna 0 si el ID es inválido.
     */
    public int obtenerVentasPorUsuarios(int id){
        if(id == 0 || id < 0){
            System.err.println("ID de usuario no valido");
            return 0;
        }

        int ventas = estadisticasRepository.obtenerVentasUsuario(id);
        return ventas;
    }

    /**
     * Obtiene el ranking de vendedores con más ventas, ordenados de mayor a menor.
     *
     * @param limite Cantidad máxima de vendedores a retornar.
     * @return Lista de vendedores rankeados.
     */
    public List<RankingVendedoresDTO> obtenerRankingVendedores(int limite) {
        if (limite <= 0) return new ArrayList<>();
        return estadisticasRepository.obtenerRankingVendedores(limite);
    }

    /**
     * Obtiene las últimas actividades del sistema combinando historial de ventas/inventario
     * y eventos de auditoría, ordenadas por fecha descendente.
     *
     * @param limite Cantidad máxima de actividades a retornar (máximo 50).
     * @return Lista de descripciones de actividades.
     */
    public List<String> obtenerUltimasActividades(int limite) {
        if (limite <= 0) {
            return new ArrayList<>();
        }
        if (limite > 50) {
            limite = 50;
        }
        // Combinar actividades existentes (ventas + inventario) con auditoría general
        List<String> res = new ArrayList<>();
        try {
            // primero, obtener las actividades ya implementadas
            List<String> actividades = estadisticasRepository.obtenerUltimasActividades(limite);
            if (actividades != null) res.addAll(actividades);

            // luego, obtener eventos de auditoría y convertir a String
            List<AuditoriaEvento> eventos = auditoriaRepository.obtenerUltimosEventos(limite);
            if (eventos != null) {
                for (AuditoriaEvento ev : eventos) {
                    String detalle = String.format("[%s] %s: %s %s", ev.getFecha(), ev.getModulo(), ev.getAccion(), ev.getDetalle() == null ? "" : ev.getDetalle());
                    res.add(detalle);
                }
            }

            // ordenar por fecha descendente si tenemos mezcla
            res.sort((a, b) -> b.compareTo(a));
        } catch (Exception e) {
            System.err.println("Error al combinar actividades y auditoría: " + e.getMessage());
            // fallback a solo actividades existentes
            return estadisticasRepository.obtenerUltimasActividades(limite);
        }

        // Limitar resultado
        if (res.size() > limite) {
            return res.subList(0, limite);
        }
        return res;
    }

    /**
     * Prepara los datos de ventas para el modelo predictivo de Prophet.
     * <p>
     * Exporta los datos a un archivo CSV que será utilizado por el script de Python.
     * Se requieren al menos 7 días de historial para entrenar el modelo.
     * </p>
     *
     * @return {@code true} si hay suficientes datos (mínimo 7 días).
     */
    public boolean prepararDatosParaIA(){
        int filasExportadas = estadisticasRepository.prepararDatosParaIA();

        if(filasExportadas <7){
            System.err.println("Datos insuficientes " + filasExportadas + "días. La IA necesita al menos 7 días");
            return false;
        }
        return true;
    }

    /**
     * Prepara los datos de stock para el modelo predictivo de Prophet.
     * <p>
     * Exporta los datos de movimientos de inventario a un archivo CSV.
     * Se requieren al menos 7 días de historial para entrenar el modelo.
     * </p>
     *
     * @return {@code true} si hay suficientes datos (mínimo 7 días).
     */
    public boolean prepararDatosStockParaIA() {

        int filasExportadas = estadisticasRepository.prepararDatosStockParaIA();


        if (filasExportadas < 7) {
            System.err.println("Datos de stock insuficientes (" + filasExportadas + "). Se requieren al menos 7 días de historial.");
            return false;
        }

        System.out.println("Datos de stock preparados con éxito.");
        return true;
    }

    /**
     * Ejecuta el modelo predictivo de Prophet para ventas.
     * <p>
     * Prepara los datos, ejecuta el script de Python {@code modelo_predictivo.py}
     * y muestra la salida por consola.
     * </p>
     */
    public void ejecutarPrediccionProphet(){
        boolean datosListos = prepararDatosParaIA();

        if(!datosListos){
            System.err.println("No se puede ejecutar la predicción, faltan datos");
        }

        System.out.println("Ejecutando la IA Predictiva");

        try{
            ProcessBuilder processBuilder = new ProcessBuilder(obtenerPythonPath(), IAManager.getIaDir() + "/modelo_predictivo.py");
            processBuilder.directory(new File(IAManager.getIaDir()));
            processBuilder.redirectErrorStream(true);

            Process procesoPython = processBuilder.start(); //Iniciamos python

            BufferedReader reader = new BufferedReader(new InputStreamReader(procesoPython.getInputStream()));
            String linea;
            System.out.println("--- Respuesta de la IA ---");
            while ((linea = reader.readLine()) != null) {
                System.out.println(linea);
            }
            System.out.println("-----------------------------------------------------------------");

            int exitCode = procesoPython.waitFor(); //esperamos a que termine el proceso
            if(exitCode == 0){
                System.out.println("Predicción terminada correctamente");
            }else{
                System.err.println("El script de python fallo, código de error "+exitCode);
            }

        }catch (Exception e){
            System.err.println("Error al ejecutar el modelo predictivo: " + e.getMessage());
        }

    }

    /**
     * Ejecuta el modelo predictivo de stock y retorna una lista de predicciones.
     * <p>
     * Prepara los datos, ejecuta {@code prediccion_stock.py}, obtiene la demanda diaria
     * estimada por producto, calcula días para agotarse, índice de riesgo y cantidad
     * sugerida de compra. Evalúa la precisión del modelo contra datos históricos.
     * </p>
     *
     * @return Lista de predicciones de stock. Vacía si no hay datos suficientes o falla la IA.
     */
    public List<PrediccionStockDTO> ejecutarPrediccionStock() {
        List<PrediccionStockDTO> predicciones = new ArrayList<>();

        if (!prepararDatosStockParaIA()) {
            return predicciones; // retornamos una lista vacía si no hay datos suficientes
        }


        try {
            ProcessBuilder processBuilder = new ProcessBuilder(obtenerPythonPath(), IAManager.getIaDir() + "/prediccion_stock.py");
            processBuilder.directory(new File(IAManager.getIaDir()));
            processBuilder.redirectErrorStream(true);
            Process procesoPython = processBuilder.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(procesoPython.getInputStream()));
            String linea;

            //  Recopilar IDs y demandas del script Python =====
            Map<Integer, Double> demandaPorProducto = new HashMap<>();
            while ((linea = reader.readLine()) != null) {
                if(linea.contains("ERROR")) continue;

                String[] partes = linea.split(",");
                if(partes.length == 2) {
                    try {
                        int idProducto = Integer.parseInt(partes[0]);
                        double demandaDiaria = Double.parseDouble(partes[1]);
                        demandaPorProducto.put(idProducto, demandaDiaria);
                    } catch (NumberFormatException e) {
                        System.err.println("Error parseando línea Python: " + linea);
                    }
                }
            }
            procesoPython.waitFor();

            //  Obtener TODOS los productos en UNA sola consulta batch =====
            Map<Integer, Producto> productosMap = estadisticasRepository.obtenerProductosPorIds(
                new ArrayList<>(demandaPorProducto.keySet())
            );

            //  Construir DTOs sin más consultas por producto =====
            for (Map.Entry<Integer, Double> entry : demandaPorProducto.entrySet()) {
                int idProducto = entry.getKey();
                double demandaDiaria = entry.getValue();

                Producto producto = productosMap.get(idProducto);
                if (producto == null) {
                    System.err.println("Advertencia: No se encontraron datos para producto ID " + idProducto);
                    continue;
                }

                int stockActual = producto.getStockActual();
                String nombreProducto = (producto.getNombre() != null && !producto.getNombre().trim().isEmpty())
                        ? producto.getNombre()
                        : "Producto #" + idProducto;
                int stockMinimo = producto.getStockMinimo();

                // Calculamos los días restantes
                int diasParaAgotarse = 0;
                if(demandaDiaria>0){
                    diasParaAgotarse = (int) (stockActual / demandaDiaria);
                }else {
                    diasParaAgotarse = 999;
                }

                // Calculamos riesgo 
                double indiceRiesgo;

                if (stockActual <= 0) {
                    indiceRiesgo = 1.0; // CRÍTICO: Ya no hay stock
                } else if (stockActual <= stockMinimo) {
                    indiceRiesgo = 0.9; // ALTO: Ya tocaste el límite mínimo del dueño
                } else if (diasParaAgotarse <= 3) {
                    indiceRiesgo = 0.8; // ALTO: Se agota en menos de 3 días
                } else if (diasParaAgotarse <= 7) {
                    indiceRiesgo = 0.5; // MEDIO: Te queda una semana
                } else if (diasParaAgotarse <= 14) {
                    indiceRiesgo = 0.3; // PREVENTIVO: Te quedan 2 semanas
                } else {
                    indiceRiesgo = 0.1; // BAJO: Hay buen stock
                }

                //Sugerencia de compra inteligente
                int cantidadSugerida = 0;
                if (indiceRiesgo >= 0.5) { // Solo sugerimos comprar si hay riesgo medio o mayor
                    // Rellenar hasta superar el mínimo + lo necesario para 7 días extra
                    cantidadSugerida = (int) Math.ceil((stockMinimo - stockActual) + (demandaDiaria * 7));
                    if (cantidadSugerida < 1) {
                        cantidadSugerida = 1; // Siempre sugerir al menos 1
                    }
                }


                // Llenamos el DTO
                PrediccionStockDTO ps = new PrediccionStockDTO();
                ps.setIdProducto(idProducto);
                ps.setNombreProducto(nombreProducto);
                ps.setStockActual(stockActual);
                ps.setDiasParaAgotarse(diasParaAgotarse);
                ps.setCantidadSugerida(cantidadSugerida);
                ps.setIndiceRiesgo(indiceRiesgo);

                predicciones.add(ps);
            }

            System.out.println("DEBUG PREDICCION: " + predicciones.size() + " predicciones generadas con consulta batch.");

            try {
                List<EvaluarPrediccionDTO> historial = estadisticasRepository.guardarPrediccion();
                double precision = calcularPrecisionIA(historial);
                System.out.println("Precisión del modelo predictivo: " + precision + "%");
            } catch (Exception e) {
                System.err.println("Error al evaluar precisión: " + e.getMessage());
            }

        } catch (Exception e) {
            System.err.println("Error en IA: " + e.getMessage());
        }

        return predicciones;
    }

    /**
     * Obtiene la ruta del ejecutable de Python, buscando primero la versión embebida
     * y luego el Python del sistema.
     *
     * @return Ruta completa al ejecutable de Python.
     */
    private String obtenerPythonPath() {
        String pythonEmbedded = IAManager.getIaDir() + "/python/python.exe";
        if (new File(pythonEmbedded).exists()) {
            return pythonEmbedded;
        }
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            return "python";
        }
        return "python3";
    }

    /**
     * Calcula la precisión promedio del modelo predictivo comparando predicciones con valores reales.
     *
     * @param historialEvaluado Lista de evaluaciones con precisión calculada.
     * @return Precisión promedio como porcentaje. Retorna 0.0 si la lista está vacía.
     */
    public double calcularPrecisionIA(List<EvaluarPrediccionDTO> historialEvaluado) {
        if(historialEvaluado.isEmpty()) return 0.0;

        double sumaPrecision = 0.0;
        for(EvaluarPrediccionDTO dto : historialEvaluado){
            sumaPrecision += dto.getPrecision();
        }

        System.out.println("Suma de precisión: " + sumaPrecision + ", Número de evaluaciones: " + historialEvaluado.size());
        return (sumaPrecision / historialEvaluado.size());
    }
}
