package com.sistema.puntoventas.service;

import com.sistema.puntoventas.controller.LoginController;
import com.sistema.puntoventas.modelo.venta;
import com.sistema.puntoventas.modelo.ventaAplicacion;
import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.modelo.moduloProducto.Platillo;
import com.sistema.puntoventas.modelo.moduloProducto.UnidadMedida;
import com.sistema.puntoventas.modelo.moduloProducto.DetallePlatillo;
import com.sistema.puntoventas.modelo.detalleVenta;


import com.sistema.puntoventas.repository.impl.DetalleVentaImpl;
import com.sistema.puntoventas.repository.impl.MovimientoRepositoryImpl;
import com.sistema.puntoventas.util.DescuentoStockUtil;

import com.sistema.puntoventas.repository.impl.PlatilloRepositoryImpl;
import com.sistema.puntoventas.repository.impl.VentaRepositoryimpl;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de negocio para la gestión de ventas del sistema.
 * <p>
 * Coordina el registro de ventas, resolución de productos/platillos desde texto,
 * cálculo de totales, descuento de inventario y consulta de historial de ventas.
 * </p>
 */
public class VentaService {
    
    DetalleVentaImpl detalleVentaImpl;
    VentaRepositoryimpl ventaRepositoryimpl;
    ProductoService productoService;
    MovimientoRepositoryImpl movimientoRepo;
    PlatilloService platilloService;
    private final AuditoriaService auditoriaService = new AuditoriaService();

    /**
     * Constructor para inyección de dependencias (usado en tests unitarios).
     *
     * @param detalleVentaImpl  Repositorio de detalles de venta.
     * @param ventaRepositoryimpl Repositorio de ventas.
     * @param productoService   Servicio de productos.
     * @param movimientoRepo    Repositorio de movimientos de inventario.
     */
    public VentaService(DetalleVentaImpl detalleVentaImpl, VentaRepositoryimpl ventaRepositoryimpl,
                        ProductoService productoService, MovimientoRepositoryImpl movimientoRepo) {
        this.detalleVentaImpl = detalleVentaImpl;
        this.ventaRepositoryimpl = ventaRepositoryimpl;
        this.productoService = productoService;
        this.movimientoRepo = movimientoRepo;
        this.platilloService = new PlatilloService();
    }

    /**
     * Inicializa el servicio con las implementaciones por defecto.
     */
    public VentaService() {
        this.detalleVentaImpl = new DetalleVentaImpl();
        this.ventaRepositoryimpl = new VentaRepositoryimpl();
        this.productoService = new ProductoService();
        this.movimientoRepo = new MovimientoRepositoryImpl();
        this.platilloService = new PlatilloService();
    }

    /**
     * Obtiene todas las ventas registradas con sus detalles (productos y platillos).
     *
     * @return Lista de ventas en formato {@link ventaAplicacion}.
     */
    public List<ventaAplicacion> traerTodasLasVentas(){
        return detalleVentaImpl.obtenerTodasLasVentas();
    }
    
    /**
     * Obtiene las fechas únicas de ventas registradas, ordenadas de más reciente a más antigua.
     *
     * @return Lista observable de fechas en formato "yyyy-MM-dd", o {@code null} si ocurre un error.
     */
    public ObservableList<String> obtenerFechasTableView(){
        try {
            List<String> listaFechas = ventaRepositoryimpl.obtenerTodasLasFechas();
            Set<String> fechasUnicas = new HashSet<>();

            for (String fechaCompleta : listaFechas) {
                fechasUnicas.add(fechaCompleta.split(" ")[0]);
            }

            List<String> resultado = new ArrayList<>(fechasUnicas);
            resultado.sort((a, b) -> b.compareTo(a)); // Orden descendente
            return FXCollections.observableArrayList(resultado);
            
        } catch (Exception e) {
            System.err.println("Error al obtener fechas: " + e.getMessage());
            return null;
        }
        

    }

    /**
     * Obtiene las ventas filtradas por fecha específica.
     *
     * @param fecha Fecha en formato "yyyy-MM-dd" para filtrar.
     * @return Lista observable de ventas de la fecha especificada, o {@code null} si ocurre un error.
     */
    public ObservableList<ventaAplicacion> obtenerVentasporFecha(String fecha){

        //formatear string fecha para solo obtener la fecha y no la hora ej: 2025-04-01 09:15:00 a 2025-04-01
        
        fecha = "%" + fecha + "%"; //% % para el LIKE del query SQL
        System.out.println("la fecha se formateó a: " + fecha);

        try {
            ObservableList<ventaAplicacion> obsListVentas = FXCollections.observableArrayList(detalleVentaImpl.obtenerTodasLasVentasporFecha(fecha));
            return obsListVentas;

        } catch (Exception e) {
            System.err.println("Error al obtener ventas por fecha: " + e.getMessage());
            return null;
        }
    }
        

    /**
     * Registra una tabla completa de ventas en la base de datos (transacción batch).
     *
     * @param tablaVentaAplicacion Lista de ventas a registrar.
     * @return {@code true} si todas las ventas se registraron exitosamente.
     */
    public Boolean subirTablaBD(ArrayList<ventaAplicacion> tablaVentaAplicacion){
        return ventaRepositoryimpl.registrarTabladeVentaCompleta(tablaVentaAplicacion);
    }

    /**
     * Registra una venta individual con su lista de productos asociados.
     * Utilizado principalmente por las suites de pruebas y lógica legacy.
     *
     * @param v          Venta a registrar.
     * @param idProductos Lista de IDs de productos vendidos.
     * @return {@code true} si el registro fue exitoso.
     */
    public Boolean guardarVenta(venta v, List<Integer> idProductos) {
        // Delegamos al repositorio pasando una lista vacía para platillos
        return ventaRepositoryimpl.registrarVentaCompleta(v, idProductos, new ArrayList<>());
    }

    /**
     * Resuelve una cadena de texto buscando coincidencias tanto en el catálogo de productos
     * como en el de platillos.
     * <p>
     * La cadena de entrada debe contener nombres separados por comas. Cada nombre se busca
     * primero en productos y luego en platillos. Si algún nombre no se encuentra, se lanza una excepción.
     * </p>
     *
     * @param input       Cadena con nombres separados por comas (ej: "Café,Sandwich").
     * @param catalogoProd Lista de productos disponibles.
     * @param catalogoPlat Lista de platillos disponibles.
     * @param ventaApp    Objeto donde se almacenan los productos y platillos encontrados.
     * @throws Exception si algún nombre no se encuentra en ningún catálogo.
     */
    public void resolverItemsVenta(String input, List<Producto> catalogoProd, List<Platillo> catalogoPlat, ventaAplicacion ventaApp) throws Exception {
        if (input == null || input.isBlank()) {
            throw new Exception("El campo de productos/platillos no puede estar vacío.");
        }

        String[] nombres = input.split(",");
        List<Producto> listaProductos = new ArrayList<>();
        List<Platillo> listaPlatillos = new ArrayList<>();
        List<String> noEncontrados = new ArrayList<>();

        for (String nombre : nombres) {
            String nombreLimpio = nombre.trim();
            if (nombreLimpio.isEmpty()) continue;

            // Intentar encontrar como producto
            Optional<Producto> prodEncontrado = catalogoProd.stream()
                .filter(p -> p.getNombre().equalsIgnoreCase(nombreLimpio))
                .findFirst();

            if (prodEncontrado.isPresent()) {
                listaProductos.add(prodEncontrado.get());
                continue;
            }

            // Intentar encontrar como platillo
            Optional<Platillo> platEncontrado = catalogoPlat.stream()
                .filter(pl -> pl.getNombre().equalsIgnoreCase(nombreLimpio))
                .findFirst();

            if (platEncontrado.isPresent()) {
                listaPlatillos.add(platEncontrado.get());
                continue;
            }

            noEncontrados.add(nombreLimpio);
        }

        if (!noEncontrados.isEmpty()) {
            throw new Exception("No se encontraron los siguientes ítems: " + String.join(", ", noEncontrados));
        }

        ventaApp.setDetalleVentas(listaProductos);
        ventaApp.setDetallePlatillos(listaPlatillos);
    }

    /**
     * Calcula la suma total de los precios basándose en los nombres de productos o platillos
     * proporcionados en una cadena separada por comas.
     *
     * @param input       Cadena con nombres separados por comas.
     * @param catalogoProd Lista de productos disponibles. Puede ser {@code null}.
     * @param catalogoPlat Lista de platillos disponibles. Puede ser {@code null}.
     * @return Suma total de precios. Retorna 0.0 si la entrada está vacía.
     */
    public double calcularTotal(String input, List<Producto> catalogoProd, List<Platillo> catalogoPlat) {
        if (input == null || input.isBlank()) {
            return 0.0;
        }

        String[] nombres = input.split(",");
        double total = 0.0;

        for (String nombre : nombres) {
            final String nombreLimpio = nombre.trim();
            if (nombreLimpio.isEmpty()) continue;

            // Buscar en catálogo de productos
            Optional<Producto> prodEncontrado = (catalogoProd == null) ? Optional.empty() : catalogoProd.stream()
                .filter(p -> p.getNombre().equalsIgnoreCase(nombreLimpio))
                .findFirst();

            if (prodEncontrado.isPresent()) {
                total += prodEncontrado.get().getPrecioVenta();
                continue;
            }

            // Buscar en catálogo de platillos
            Optional<Platillo> platEncontrado = (catalogoPlat == null) ? Optional.empty() : catalogoPlat.stream()
                .filter(pl -> pl.getNombre().equalsIgnoreCase(nombreLimpio))
                .findFirst();

            if (platEncontrado.isPresent()) {
                total += platEncontrado.get().getPrecio();
            }
        }
        return total;
    }

    /**
     * Procesa y construye una nueva venta con toda la información necesaria.
     * <p>
     * Crea los objetos {@link venta} y {@link ventaAplicacion} con los datos proporcionados,
     * asociando la venta al usuario logueado actualmente.
     * </p>
     *
     * @param totalStr  Total de la venta en formato texto.
     * @param cantidad  Cantidad de items.
     * @param fecha     Fecha y hora de la venta.
     * @param pago      Tipo de pago.
     * @param desc      Descripción de la venta.
     * @param productos Lista de productos vendidos.
     * @param platillos Lista de platillos vendidos.
     * @return Objeto {@link ventaAplicacion} listo para persistir.
     * @throws Exception si el total no tiene un formato numérico válido.
     */
    public ventaAplicacion procesarNuevaVentaApp(String totalStr, int cantidad, String fecha, String pago, String desc, List<Producto> productos, List<Platillo> platillos) throws Exception {
        double total;


        try {
            total = Double.parseDouble(totalStr);
        } catch (NumberFormatException e) {
            throw new Exception("El total de la venta no tiene un formato numérico válido.");
        }

        venta v = new venta();
        v.setTotalVenta(total);
        v.setFechaHora(fecha);
        v.setCantidad(cantidad);
        v.setTipoPago(pago);
        v.setDescripcion(desc);
        v.setIdUsuario(LoginController.usuarioLogueado.getId());

        ventaAplicacion nuevaVentaApp = new ventaAplicacion();
        nuevaVentaApp.setVenta(v);
        nuevaVentaApp.setDetalleVentas(productos);
        nuevaVentaApp.setDetallePlatillos(platillos);
        nuevaVentaApp.setPrecioUnitario(calcularPrecioUnitario(total, cantidad));
        return nuevaVentaApp;
    }

    /**
     * Calcula el precio unitario de un producto o platillo dividiendo el total entre la cantidad.
     *
     * @param total    Total de la venta.
     * @param cantidad Cantidad de unidades.
     * @return Precio por unidad. Retorna 0.0 si la cantidad es 0.
     */
    public double calcularPrecioUnitario(double total, int cantidad) {
        if (cantidad <= 0) {
            return 0.0;
        }
        return total / cantidad;
    }

    /**
     * Valida el stock disponible de productos y platillos antes de agregarlos a la tabla de ventas.
     * <p>
     * Para productos: verifica que el stock actual sea mayor o igual a la cantidad solicitada.
     * Para platillos: verifica que haya fabricados disponibles o ingredientes suficientes.
     * Retorna bloqueos (sin stock total, impide agregar) y advertencias (stock parcial, permite agregar).
     * </p>
     *
     * @param productos Lista de productos a validar.
     * @param platillos Lista de platillos a validar.
     * @param cantidad  Cantidad solicitada por el usuario.
     * @return Resultado con listas de bloqueos y advertencias.
     */
    public ResultadoValidacionStock validarStockDisponible(List<Producto> productos, List<Platillo> platillos, int cantidad) {
        List<String> bloqueos = new ArrayList<>();
        List<String> advertencias = new ArrayList<>();

        if (productos != null) {
            for (Producto p : productos) {
                try {
                    Producto producto = productoService.obtenerProductoPorId(p.getId());
                    if (producto == null) continue;

                    if (producto.getStockActual() <= 0) {
                        bloqueos.add(p.getNombre() + " no tiene stock disponible.");
                    } else if (producto.getStockActual() < cantidad) {
                        advertencias.add(p.getNombre() + " tiene stock insuficiente (disponible: " + producto.getStockActual() + ", solicitado: " + cantidad + ").");
                    }
                } catch (Exception e) {
                    System.err.println("[STOCK] Error al validar stock de producto: " + e.getMessage());
                }
            }
        }

        if (platillos != null && !platillos.isEmpty()) {
            List<Platillo> platillosConReceta;
            try {
                platillosConReceta = platilloService.obtenerPlatillosConRecetaCompleta();
            } catch (Exception e) {
                System.err.println("[STOCK] Error al cargar catálogo de platillos: " + e.getMessage());
                return new ResultadoValidacionStock(bloqueos, advertencias);
            }

            for (Platillo pl : platillos) {
                try {
                    Platillo platillo = platillosConReceta.stream()
                        .filter(p -> p.getId() == pl.getId())
                        .findFirst()
                        .orElse(null);
                    if (platillo == null) continue;

                    if (platillo.getFabricados() >= cantidad) {
                        continue;
                    }

                    int fabricables = platilloService.calcularStockDisponibleTiempoReal(platillo);
                    if (fabricables <= 0) {
                        bloqueos.add(pl.getNombre() + " no tiene stock ni ingredientes suficientes.");
                    } else if (fabricables < cantidad) {
                        advertencias.add(pl.getNombre() + " tiene stock insuficiente (disponible: " + fabricables + ", solicitado: " + cantidad + ").");
                    }
                } catch (Exception e) {
                    bloqueos.add(pl.getNombre() + " no se pudo validar su stock.");
                }
            }
        }

        return new ResultadoValidacionStock(bloqueos, advertencias);
    }

    /**
     * Descuenta el stock de productos y los ingredientes de los platillos vendidos.
     * <p>
     * Para productos: descuenta 1 unidad del stock actual.
     * Para platillos: primero verifica si hay fabricados disponibles. Si los hay, descuenta 1 de fabricados.
     * Si no hay, descuenta ingredientes según su unidad de medida (UNIDAD descuenta de stockActual,
     * GRAMOS/MILILITROS descuenta de cantidad con rollover a nuevo paquete si se agota).
     * </p>
     *
     * @param productos Lista de productos vendidos (descuenta 1 unidad cada uno).
     * @param platillos Lista de platillos vendidos (descuenta según la receta).
     */
    public void descontarProductoyPlatillo(List<Producto> productos, List<Platillo> platillos) {
        System.out.println("[STOCK] Iniciando proceso de descuento de inventario...");
        if (productos != null) {
            for (Producto p : productos) {
                try {
                    Producto latestProd = productoService.obtenerProductoPorId(p.getId());
                    if (latestProd == null) continue;

                    // descontar, se asume que es unidad por defecto
                    
                    if (latestProd.getStockActual() > 0) { // verifica no descontar negativo

                        System.out.println("[STOCK] Descontando 1 unidad de stockActual: " + p.getNombre());
                        movimientoRepo.actualizarStockFisico(p.getId(), -1);
                    } else {
                        System.err.println("[STOCK] Stock insuficiente para: " + p.getNombre() + ". Omitiendo descuento.");
                    }
                    
                } catch (Exception e) {
                    System.err.println("Error al descontar producto: " + e.getMessage());
                }
            }
        }

        if (platillos != null) {
            for (Platillo platillo : platillos) {
                System.out.println("[INVENTARIO] Procesando receta del Platillo: " + platillo.getNombre());

                if (platillo.getFabricados() > 0) {
                    platillo.setFabricados(platillo.getFabricados() - 1);
                    new PlatilloRepositoryImpl().actualizarFabricados(platillo.getId(), platillo.getFabricados());
                    System.out.println("[STOCK] Descontando 1 fabricado de: " + platillo.getNombre() + " (quedan " + platillo.getFabricados() + ")");
                    continue;
                }

                if (platillo.getIngrediente() != null) {
                    for (DetallePlatillo detalle : platillo.getIngrediente()) {
                        Producto prod = detalle.getProducto();
                        if (prod == null) continue;

                        try {
                            int idProductoIngrediente = prod.getId();
                            Producto latestIng = productoService.obtenerProductoPorId(idProductoIngrediente);
                        
                            if (latestIng == null || latestIng.getUnidadMedida() == null) {
                                System.err.println("[ERROR] Datos de ingrediente incompletos para: " + prod.getNombre());
                                continue;
                            }

                            if (latestIng.getUnidadMedida() == UnidadMedida.UNIDAD) {
                                int cantidadADescontar = (int) detalle.getCantidadIngrediente();
                                if (latestIng.getStockActual() >= cantidadADescontar) {
                                    movimientoRepo.actualizarStockFisico(idProductoIngrediente, -cantidadADescontar);
                                    System.out.println("[STOCK] " + prod.getNombre()
                                            + " | ANTES: stockActual=" + latestIng.getStockActual()
                                            + " | DESCONTADO: " + cantidadADescontar + " unidades"
                                            + " | DESPUÉS: stockActual=" + (latestIng.getStockActual() - cantidadADescontar));
                                    System.out.println("==========================================================================================");
                                } else {
                                    System.err.println("[STOCK] Stock insuficiente para ingrediente: " + prod.getNombre());
                                }
                            } else {
                                    double cantidadADescontar = detalle.getCantidadIngrediente();
                                    DescuentoStockUtil.ResultadoDescuento resultado = DescuentoStockUtil.calcularDescuentoGramos(
                                            latestIng.getCantidad(), latestIng.getStockActual(),
                                            latestIng.getCantidadDefault(), cantidadADescontar);

                                    if (resultado.isExitoso()) {
                                        if (resultado.getCambioStock() != 0) {
                                            movimientoRepo.actualizarStockFisico(idProductoIngrediente, resultado.getCambioStock());
                                        }
                                        if (resultado.getCambioCantidad() != 0) {
                                            movimientoRepo.actualizarCantidadFisica(idProductoIngrediente, resultado.getCambioCantidad());
                                        }
                                        System.out.println("[STOCK] " + prod.getNombre()
                                                + " | ANTES: stockActual=" + latestIng.getStockActual()
                                                + ", cantidad=" + latestIng.getCantidad() + "g"
                                                + ", capacidad=" + latestIng.getCantidadDefault() + "g"
                                                + " | DESCONTADO: " + cantidadADescontar + "g"
                                                + " | CAMBIO: stock=" + resultado.getCambioStock()
                                                + ", cantidad=" + resultado.getCambioCantidad() + "g"
                                                + " | DESPUÉS: stockActual=" + (latestIng.getStockActual() + resultado.getCambioStock())
                                                + ", cantidad=" + (latestIng.getCantidad() + resultado.getCambioCantidad()) + "g");
                                        System.out.println("==========================================================================================");
                                    } else {
                                        System.err.println("[STOCK] Stock insuficiente para ingrediente: " + prod.getNombre());
                                    }
                        }
                        } catch (Exception e) {
                            System.err.println("Error al descontar ingrediente: " + e.getMessage());
                        }
                    }
                }
            }
        }
        System.out.println("[STOCK] Proceso de descuento finalizado.");
    }

    /**
     * Anula una venta marcada como activa, restaura el stock descontado y registra auditoría.
     * <p>
     * Para productos: restaura +1 al stock actual.
     * Para platillos: si tiene fabricados disponibles, restaura +1 fabricado.
     * Si no tiene fabricados, restaura los ingredientes según su unidad de medida.
     * </p>
     *
     * @param idVenta ID de la venta a anular.
     * @return {@code true} si la anulación fue exitosa.
     */
    public boolean anularVenta(int idVenta) {
        ventaAplicacion ventaApp = obtenerVentaAplicacionPorId(idVenta);
        if (ventaApp == null) {
            System.err.println("[ANULACION] Venta no encontrada: #" + idVenta);
            return false;
        }

        ventaRepositoryimpl.anularVenta(idVenta);

        for (Producto p : ventaApp.getDetalleVentas()) {
            try {
                movimientoRepo.actualizarStockFisico(p.getId(), +1);
                System.out.println("[ANULACION] Stock restaurado: " + p.getNombre() + " (+1)");
            } catch (Exception e) {
                System.err.println("[ANULACION] Error al restaurar stock de " + p.getNombre() + ": " + e.getMessage());
            }
        }

        for (Platillo platillo : ventaApp.getDetallePlatillos()) {
            try {
                Platillo platilloConReceta = platilloService.obtenerPlatillosConRecetaCompleta().stream()
                    .filter(p -> p.getId() == platillo.getId())
                    .findFirst()
                    .orElse(null);

                if (platilloConReceta != null && platilloConReceta.getFabricados() > 0) {
                    new PlatilloRepositoryImpl().actualizarFabricados(platillo.getId(), platilloConReceta.getFabricados() + 1);
                    System.out.println("[ANULACION] Fabricado restaurado: " + platillo.getNombre() + " (+1)");
                } else if (platilloConReceta != null) {
                    restaurarIngredientesPlatillo(platilloConReceta);
                }
            } catch (Exception e) {
                System.err.println("[ANULACION] Error al restaurar platillo " + platillo.getNombre() + ": " + e.getMessage());
            }
        }

        auditoriaService.registrar("Ventas", "Venta", "Anulación",
            "Se anuló la venta #" + idVenta);

        return true;
    }

    /**
     * Obtiene una venta individual en formato ventaAplicacion por su ID.
     *
     * @param idVenta ID de la venta a buscar.
     * @return La venta encontrada, o {@code null} si no existe.
     */
    private ventaAplicacion obtenerVentaAplicacionPorId(int idVenta) {
        List<ventaAplicacion> todas = detalleVentaImpl.obtenerTodasLasVentas();
        return todas.stream()
            .filter(v -> v.getVenta().getIdVenta() == idVenta)
            .findFirst()
            .orElse(null);
    }

    /**
     * Restaura los ingredientes de un platillo al stock (inverso del descuento por venta).
     *
     * @param platillo Platillo con su receta completa cargada.
     */
    private void restaurarIngredientesPlatillo(Platillo platillo) {
        if (platillo.getIngrediente() == null) return;

        for (DetallePlatillo detalle : platillo.getIngrediente()) {
            Producto prod = detalle.getProducto();
            if (prod == null) continue;

            try {
                int idProducto = prod.getId();
                if (prod.getUnidadMedida() == UnidadMedida.UNIDAD) {
                    int cantidad = (int) detalle.getCantidadIngrediente();
                    movimientoRepo.actualizarStockFisico(idProducto, +cantidad);
                    System.out.println("[ANULACION] Ingrediente restaurado: " + prod.getNombre() + " (+" + cantidad + " unidades)");
                } else {
                    double cantidad = detalle.getCantidadIngrediente();
                    movimientoRepo.actualizarCantidadFisica(idProducto, +cantidad);
                    System.out.println("[ANULACION] Ingrediente restaurado: " + prod.getNombre() + " (+" + cantidad + "g/ml)");
                }
            } catch (Exception e) {
                System.err.println("[ANULACION] Error al restaurar ingrediente " + prod.getNombre() + ": " + e.getMessage());
            }
        }
    }

    public record ResultadoValidacionStock(List<String> bloqueos, List<String> advertencias) {
        public boolean hayBloqueos() { return !bloqueos.isEmpty(); }
        public boolean hayAdvertencias() { return !advertencias.isEmpty(); }
    }

}
