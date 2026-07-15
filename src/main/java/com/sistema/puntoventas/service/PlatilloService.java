package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.moduloProducto.*;
import com.sistema.puntoventas.repository.impl.MovimientoRepositoryImpl;
import com.sistema.puntoventas.repository.impl.PlatilloRepositoryImpl;
import com.sistema.puntoventas.repository.impl.ProductoRepositoryImpl;
import com.sistema.puntoventas.repository.moduloProductos.IPlatilloRepository;
import com.sistema.puntoventas.repository.moduloProductos.IProductoRepository;
import com.sistema.puntoventas.util.DescuentoStockUtil;

import java.util.List;

/**
 * Servicio de negocio para la gestión de platillos y sus recetas.
 * <p>
 * Coordina operaciones CRUD de platillos, cálculo de costos de producción,
 * validación de stock de ingredientes, fabricación y descuento en ventas.
 * Registra eventos de auditoría en cada operación relevante.
 * </p>
 */
public class PlatilloService {

    private IPlatilloRepository platilloRepository;
    private IProductoRepository productoRepository;
    private AuditoriaService auditoriaService;
    private MovimientoRepositoryImpl movimientoRepo;
    private ProductoService productoService;

    /**
     * Inicializa el servicio con las implementaciones por defecto de los repositorios.
     */
    public PlatilloService(){
        this.platilloRepository = new PlatilloRepositoryImpl();
        this.productoRepository = new ProductoRepositoryImpl();
        this.auditoriaService = new AuditoriaService();
        this.movimientoRepo = new MovimientoRepositoryImpl();
        this.productoService = new ProductoService();
    }

    /**
     * Verifica si ya existe un platillo con el nombre especificado, excluyendo un ID dado.
     *
     * @param nombre Nombre a validar. Se compara sin considerar mayúsculas/minúsculas.
     * @param id      ID del platillo a excluir de la búsqueda (para edición). Usar 0 para registro nuevo.
     * @return {@code true} si el nombre ya está registrado en otro platillo.
     */
    public boolean existeNomre(String nombre, int id){
        return platilloRepository.existeNombre(nombre, id);
    }

    /**
     * Registra un nuevo platillo en el sistema después de validar todas las reglas de negocio.
     * <p>
     * Valida nombre único, precio de venta mayor a costo de producción, y tipo de producto PLATILLO.
     * Registra evento de auditoría {@code NUEVO INGRESO} al completarse exitosamente.
     * </p>
     *
     * @param platillo Platillo a registrar. No debe ser nulo.
     * @throws Exception si el platillo es nulo, tiene campos inválidos, el nombre ya existe,
     *                   el precio es menor al costo de producción, o falla el guardado.
     */
    public void registrarPlatillo(Platillo platillo) throws Exception {
        if (platillo == null) {
            throw new Exception("El platillo no puede ser nulo");
        }

        if (platillo.getNombre() == null || platillo.getNombre().trim().isEmpty()) {
            throw new Exception("El nombre del platillo es obligatorio.");
        }

        if (platillo.getPrecio() <= 0) {
            throw new Exception("El platillo debe tener un precio de venta mayor a cero.");
        }

        if(platillo.getPrecio() < platillo.getCostoProduccion()) {
            throw new Exception("El precio de venta no puede ser menor al costo de producción.");
        }

        // Validar que el nombre del platillo sea único
        if (platilloRepository.existeNombre(platillo.getNombre().trim(), 0)) {
            throw new Exception("Ya existe un platillo con el nombre '" + platillo.getNombre() + "'.");
        }


       if(platillo.getTipoProducto() == TipoProducto.PLATILLO) {
           platilloRepository.registrarPlatillo(platillo);
           System.out.println("Platillo registrado exitosamente: " + platillo.getNombre());

           boolean auditoriaRegistrada = auditoriaService.registrar("PLATILLOS", "PRODUCTOS", "NUEVO INGRESO", "Se agregó el platillo: " + platillo.getNombre());
           if (!auditoriaRegistrada) {
               throw new Exception("El producto se registro, pero no se pudo guardar el evento de auditoria.");
           }
           System.out.println("Evento registrado NUEVO INGRESO para el platillo: " + platillo.getNombre());


       } else {
           throw new Exception("El tipo de producto debe ser PLATILLO para registrar un platillo.");
       }

    }

    /**
     * Obtiene la lista completa de platillos registrados en el sistema.
     *
     * @return Lista de platillos.
     * @throws Exception si ocurre un error al acceder a la base de datos.
     */
    public List<Platillo> obtenerPlatillos() throws Exception {

        return platilloRepository.obtenerPlatillos();
    }

    /**
     * Obtiene la lista de productos que son ingredientes (tipo SOLO_INVENTARIO).
     *
     * @return Lista de productos ingredientes.
     * @throws Exception si ocurre un error al acceder a la base de datos.
     */
    public List<Producto> obtenerIngredientes() throws Exception{
        return productoRepository.buscarPorTipoProducto(TipoProducto.SOLO_INVENTARIO);
    }

    /**
     * Recupera la lista de platillos activos incluyendo su receta completa
     * y los datos detallados de cada ingrediente (Unidad de Medida, etc).
     *
     * @return Lista de platillos con receta completa.
     * @throws Exception si ocurre un error al acceder a la base de datos.
     */
    public List<Platillo> obtenerPlatillosConRecetaCompleta() throws Exception {
        return platilloRepository.obtenerPlatillosConRecetaCompleta();
    }

    /**
     * Calcula el costo de un ingrediente individual según su unidad de medida.
     * <p>
     * Para productos medidos en GRAMOS o MILILITROS, convierte la cantidad utilizada
     * a kilogramos/litros antes de multiplicar por el precio de compra.
     * </p>
     *
     * @param detalle Detalle del ingrediente con la cantidad utilizada.
     * @return Costo del ingrediente. Retorna 0.0 si el detalle o producto es nulo.
     */
    public double calcularCostoIngrediente(DetallePlatillo detalle) {
        double  costoIngrediente = 0.0;
        if (detalle == null || detalle.getProducto() == null) {
            return 0.0;
        }

        Producto producto = detalle.getProducto();
        double precioCompra = producto.getPrecioCompra();
        double cantidadUtilizada = detalle.getCantidadIngrediente();

        if (precioCompra <= 0 || cantidadUtilizada <= 0) {
            return 0.0;
        }

        UnidadMedida unidad = producto.getUnidadMedida();


        if (unidad == UnidadMedida.GRAMOS || unidad == UnidadMedida.MILILITROS) {
            costoIngrediente = precioCompra * (cantidadUtilizada / 1000.0);
            System.out.println("costo por ingrediente" + costoIngrediente  );
            return costoIngrediente;
        }


        costoIngrediente = precioCompra * cantidadUtilizada;
        System.out.println("costo por ingrediente" + costoIngrediente  );
        return costoIngrediente;
    }

    /**
     * Calcula el costo total de producción de un platillo sumando el costo de todos sus ingredientes.
     *
     * @param platillo Platillo cuyo costo se calculará. Se asigna el resultado en {@code costoProduccion}.
     */
    public void calcularCostoProduccion(Platillo platillo) {
        double costoTotal = 0.0;

        if (platillo.getIngrediente() != null) {
            for (DetallePlatillo detalle : platillo.getIngrediente()) {
                costoTotal += calcularCostoIngrediente(detalle);
            }
        }

        platillo.setCostoProduccion(costoTotal);
    }

    /**
     * Valida que haya stock suficiente del ingrediente considering cantidades acumuladas
     * en la receta actual del platillo.
     * <p>
     * La validación actual está comentada (deshabilitada), pero la estructura permite
     * verificar stock acumulado por ingrediente.
     * </p>
     *
     * @param ingrediente         Producto ingrediente a validar.
     * @param cantidadNueva       Cantidad nueva a agregar.
     * @param ingredientesActuales Lista de ingredientes actuales del platillo.
     * @throws Exception si el ingrediente es nulo o la cantidad es menor o igual a cero.
     */
    public void validarStockIngredientes(Producto ingrediente, double cantidadNueva, List<DetallePlatillo> ingredientesActuales) throws Exception{
        if(ingrediente == null){
            throw new Exception("Debes seleccionar un ingrediente");
        }

        if(cantidadNueva <= 0){
            throw new Exception("La cantidad del ingrediente debe ser mayor a cero");
        }

        double cantidadAcumulada = 0.0;
        if(ingredientesActuales != null){
            for (DetallePlatillo detalle : ingredientesActuales){
                if(detalle.getProducto() != null && detalle.getProducto().getId() == ingrediente.getId()){
                    cantidadAcumulada += detalle.getCantidadIngrediente();
                }
            }
        }

        double totalRequerido = cantidadAcumulada + cantidadNueva;

        // Determinamos el stock disponible según la unidad de medida
        double stockDisponible = (ingrediente.getUnidadMedida() == UnidadMedida.UNIDAD) 
                                 ? ingrediente.getStockActual() 
                                 : ingrediente.getCantidad();

       /* if(totalRequerido > stockDisponible){
            throw new Exception("No hay suficiente stock del ingrediente '"
                    + ingrediente.getNombre() + "'. Stock actual: "
                    + stockDisponible + ", cantidad requerida: " + totalRequerido);
        }*/

    }

    /**
     * Convierte la cantidad ingresada según la unidad de medida del producto.
     * <p>
     * Actualmente retorna la cantidad sin conversión para todos los tipos de unidad.
     * </p>
     *
     * @param producto         Producto con la unidad de medida.
     * @param cantidadIngresada Cantidad a convertir.
     * @return La cantidad convertida.
     */
    public double convertirCantidad(Producto producto, double cantidadIngresada){
        if(producto.getUnidadMedida() != null){
            switch (producto.getUnidadMedida()){
                case GRAMOS:
                case MILILITROS:
                    //return cantidadIngresada / 1000.0;
                    return cantidadIngresada;
                
                default:
                    return cantidadIngresada;
            }
        }

        return cantidadIngresada;
    }

    /**
     * Calcula cuántas unidades de un platillo se pueden fabricar con el stock actual de ingredientes.
     * <p>
     * Para productos medidos en GRAMOS/MILILITROS, calcula el stock total real:
     * {@code cantidad + (stockActual - 1) × cantidadDefault}. El resultado es el mínimo
     * entre todos los ingredientes (factor limitante).
     * </p>
     *
     * @param platillo Platillo a evaluar. No debe ser nulo.
     * @return Cantidad máxima de unidades fabricables. Retorna 0 si no hay ingredientes.
     * @throws Exception si el platillo es nulo, tiene ingredientes inválidos, o stock negativo.
     */
    public int calcularStockDisponibleTiempoReal(Platillo platillo) throws Exception {
        if (platillo == null) {
            throw new Exception("El platillo no puede ser nulo.");
        }

        List<DetallePlatillo> ingredientes = platillo.getIngrediente();
        if (ingredientes == null || ingredientes.isEmpty()) {
            return 0;
        }

        int stockPosible = Integer.MAX_VALUE;

        for (DetallePlatillo detalle : ingredientes) {
            if (detalle == null || detalle.getProducto() == null) {
                throw new Exception("Hay un ingrediente inválido en la receta del platillo.");
            }

            Producto ingrediente = detalle.getProducto();
            double cantidadRequerida = detalle.getCantidadIngrediente();

            if (cantidadRequerida <= 0) {
                throw new Exception("La cantidad requerida del ingrediente '" + ingrediente.getNombre() + "' debe ser mayor a cero.");
            }

            // Stock real basado en la unidad de medida
            double stockDisponible;
            if (ingrediente.getUnidadMedida() == UnidadMedida.UNIDAD) {
                stockDisponible = ingrediente.getStockActual();
            } else {
                // Gramos/Mililitros: stock total = paquete abierto + paquetes cerrados
                if (ingrediente.getStockActual() <= 0) {
                    stockDisponible = ingrediente.getCantidad();
                } else {
                    stockDisponible = ingrediente.getCantidad()
                            + (ingrediente.getStockActual() - 1) * ingrediente.getCantidadDefault();
                }
            }

            if (stockDisponible < 0) {
                throw new Exception("El stock del ingrediente '" + ingrediente.getNombre() + "' no puede ser negativo.");
            }

            int stockPorIngrediente = (int) Math.floor(stockDisponible / cantidadRequerida);
            stockPosible = Math.min(stockPosible, stockPorIngrediente);
        }

        System.out.println("Stock posible para el platillo '" + platillo.getNombre() + "': " + stockPosible);
        return Math.max(stockPosible, 0);
    }

    /**
     * Actualiza los datos de un platillo existente en el sistema.
     * <p>
     * Valida todos los campos obligatorios, nombre único y recalcula el costo de producción.
     * Registra evento de auditoría {@code ACTUALIZACION} al completarse exitosamente.
     * </p>
     *
     * @param platillo Platillo con los datos actualizados. No debe ser nulo.
     * @return {@code true} si la actualización fue exitosa.
     * @throws Exception si el platillo es nulo, tiene campos inválidos, el nombre ya existe
     *                   en otro registro, o falla la operación en base de datos.
     */
    public boolean actualizarPlatillo(Platillo platillo) throws Exception {
        if (platillo == null) {
            throw new Exception("El platillo no puede ser nulo");
        }

        if (platillo.getId() <= 0) {
            throw new Exception("El ID del platillo no es válido.");
        }

        if (platillo.getNombre() == null || platillo.getNombre().trim().isEmpty()) {
            throw new Exception("El nombre del platillo es obligatorio.");
        }

        if (platillo.getPrecio() <= 0) {
            throw new Exception("El precio de venta debe ser mayor a cero.");
        }



        if (platillo.getCategoria() == null || platillo.getCategoria().getId() <= 0) {
            throw new Exception("Debe seleccionar una categoría válida.");
        }

        if (platillo.getTipoProducto() != TipoProducto.PLATILLO) {
            throw new Exception("El tipo de producto debe ser PLATILLO para actualizar un platillo.");
        }

        String nombreNormalizado = platillo.getNombre().trim();
        if (platilloRepository.existeNombre(nombreNormalizado, platillo.getId())) {
            throw new Exception("Ya existe un platillo con el nombre '" + nombreNormalizado + "'.");
        }

        platillo.setNombre(nombreNormalizado);
        calcularCostoProduccion(platillo);

        if(platillo.getPrecio() < platillo.getCostoProduccion()) {
            throw new Exception("El precio de venta no puede ser menor al costo de producción.");
        }

        boolean actualizado = platilloRepository.actualizarPlatillo(platillo);
        System.out.println("Platillo actualizado" +platillo.getNombre());

        if (!actualizado) {
            throw new Exception("No se pudo actualizar el platillo en la base de datos.");
        }

        boolean auditoriaRegistrada = auditoriaService.registrar("PLATILLOS", "Platillo", "ACTUALIZACION", "Se actualizo el platillo: " + platillo.getNombre());
        if (!auditoriaRegistrada) {
            throw new Exception("El producto se registro, pero no se pudo guardar el evento de auditoria.");
        }
        System.out.println("Evento registrado ACTUALIZACION para el platillo: " + platillo.getNombre());




        return true;
    }

    /**
     * Elimina un platillo del sistema si no está asociado a ventas.
     * <p>
     * Si el platillo tiene ventas asociadas, retorna un mensaje indicando que no se puede eliminar.
     * Registra evento de auditoría {@code ELIMINACION} al completarse exitosamente.
     * </p>
     *
     * @param id ID del platillo a eliminar. Debe ser mayor a 0.
     * @return Mensaje descriptivo del resultado: "ELIMINADO" o indicando que tiene ventas asociadas.
     * @throws Exception si el ID es inválido, el platillo no existe, o falla la operación.
     */
    public String eliminarPlatillo(int id) throws Exception {
        if (id <= 0) {
            throw new Exception("ID de platillo no válido.");
        }

        Platillo platillo = platilloRepository.obtenerPlatilloPorId(id);
        if (platillo == null) {
            throw new Exception("El platillo no existe.");
        }

        boolean asociadoVenta = platilloRepository.estaAsociadoVenta(id);
        if (asociadoVenta) {
            return "Este platillo está asociado a una venta y no se puede eliminar.";

        }

        boolean eliminado = platilloRepository.eliminarPlatillo(id);
        System.out.println("Platillo eliminado"+platillo.getNombre());
        if (!eliminado) {
            throw new Exception("Error al eliminar el platillo.");
        }

        boolean auditoriaRegistrada = auditoriaService.registrar("PLATILLOS", "Platillo", "ELIMINACION", "Se actualizó el platillo: " + platillo.getNombre());
        if (!auditoriaRegistrada) {
            throw new Exception("El producto se registro, pero no se pudo guardar el evento de auditoria.");
        }
        System.out.println("Evento registrado ELIMINACION para el platillo: " + platillo.getNombre());


        return "ELIMINADO";
    }

    /**
     * Desactiva un platillo sin eliminarlo del sistema.
     * <p>
     * Un platillo desactivado no aparece en el catálogo pero mantiene su historial de ventas.
     * Registra evento de auditoría {@code DESACTIVACION}.
     * </p>
     *
     * @param id ID del platillo a desactivar. Debe ser mayor a 0.
     * @return {@code true} si la desactivación fue exitosa.
     * @throws Exception si el ID es inválido, el platillo no existe, o falla la operación.
     */
    public boolean desactivarPlatillo(int id) throws Exception {
        if (id <= 0) {
            throw new Exception("ID de platillo no válido.");
        }

        Platillo platillo = platilloRepository.obtenerPlatilloPorId(id);
        if (platillo == null) {
            throw new Exception("El platillo no existe.");
        }

        boolean desactivado = platilloRepository.desactivarPlatillo(id);
        if (!desactivado) {
            throw new Exception("No se pudo desactivar el platillo.");
        }

        boolean auditoriaRegistrada = auditoriaService.registrar("PLATILLOS", "Platillo", "DESACTIVACION", "Se desactivo el platillo: " + platillo.getNombre());
        if (!auditoriaRegistrada) {
            throw new Exception("El platillo se desactivo, pero no se pudo guardar el evento de auditoria.");
        }
        System.out.println("Evento registrado DESACTIVACION para el platillo: " + platillo.getNombre());

        return true;
    }

    /**
     * Fabrica una cantidad específica de un platillo descontando ingredientes del inventario.
     * <p>
     * Verifica que la cantidad solicitada no supere los fabricables disponibles.
     * Para cada unidad a fabricar, descuenta ingredientes según su unidad de medida:
     * UNIDAD descuenta de {@code stockActual}, GRAMOS/MILILITROS descuenta de {@code cantidad}
     * y abre un nuevo paquete si se agota. Incrementa el contador de fabricados al finalizar.
     * </p>
     *
     * @param platillo Platillo a fabricar. No debe ser nulo.
     * @param cantidad Unidades a fabricar. Debe ser mayor a 0 y no superar los fabricables.
     * @throws Exception si el platillo es nulo, la cantidad es inválida, o no hay suficientes ingredientes.
     */
    public void fabricarPlatillo(Platillo platillo, int cantidad) throws Exception {
        if (platillo == null) {
            throw new Exception("El platillo no puede ser nulo.");
        }
        if (cantidad <= 0) {
            throw new Exception("La cantidad a fabricar debe ser mayor a 0.");
        }

        int fabricables = calcularStockDisponibleTiempoReal(platillo);
        if (cantidad > fabricables) {
            throw new Exception("No hay suficientes ingredientes. Solo se pueden fabricar " + fabricables + " unidades.");
        }

        for (DetallePlatillo detalle : platillo.getIngrediente()) {
            Producto prod = detalle.getProducto();
            if (prod == null) continue;

            int idProductoIngrediente = prod.getId();
            Producto ingredienteActual = productoService.obtenerProductoPorId(idProductoIngrediente);
            if (ingredienteActual == null || ingredienteActual.getUnidadMedida() == null) continue;

            if (ingredienteActual.getUnidadMedida() == UnidadMedida.UNIDAD) {
                int cantidadTotal = cantidad * (int) detalle.getCantidadIngrediente();
                if (ingredienteActual.getStockActual() >= cantidadTotal) {
                    movimientoRepo.actualizarStockFisico(idProductoIngrediente, -cantidadTotal);
                }
            } else {
                double cantidadTotal = cantidad * detalle.getCantidadIngrediente();
                DescuentoStockUtil.ResultadoDescuento resultado = DescuentoStockUtil.calcularDescuentoGramos(
                        ingredienteActual.getCantidad(), ingredienteActual.getStockActual(),
                        ingredienteActual.getCantidadDefault(), cantidadTotal);

                if (resultado.isExitoso()) {
                    if (resultado.getCambioStock() != 0) {
                        movimientoRepo.actualizarStockFisico(idProductoIngrediente, resultado.getCambioStock());
                    }
                    if (resultado.getCambioCantidad() != 0) {
                        movimientoRepo.actualizarCantidadFisica(idProductoIngrediente, resultado.getCambioCantidad());
                    }
                } else {
                    System.err.println("[STOCK] Stock insuficiente para ingrediente: " + prod.getNombre());
                }
            }
        }

        int nuevosFabricados = platillo.getFabricados() + cantidad;
        platillo.setFabricados(nuevosFabricados);
        platilloRepository.actualizarFabricados(platillo.getId(), nuevosFabricados);

        auditoriaService.registrar("PLATILLOS", "Platillo", "FABRICACION",
                "Se fabricaron " + cantidad + " unidades de: " + platillo.getNombre());
    }

}
