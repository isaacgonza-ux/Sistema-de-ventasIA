package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.moduloProducto.*;
import com.sistema.puntoventas.repository.impl.MovimientoRepositoryImpl;
import com.sistema.puntoventas.repository.impl.PlatilloRepositoryImpl;
import com.sistema.puntoventas.repository.impl.ProductoRepositoryImpl;
import com.sistema.puntoventas.repository.moduloProductos.IPlatilloRepository;
import com.sistema.puntoventas.repository.moduloProductos.IProductoRepository;

import java.util.List;

public class PlatilloService {

    private IPlatilloRepository platilloRepository;
    private IProductoRepository productoRepository;
    private AuditoriaService auditoriaService;
    private MovimientoRepositoryImpl movimientoRepo;
    private ProductoService productoService;

    public PlatilloService(){
        this.platilloRepository = new PlatilloRepositoryImpl();
        this.productoRepository = new ProductoRepositoryImpl();
        this.auditoriaService = new AuditoriaService();
        this.movimientoRepo = new MovimientoRepositoryImpl();
        this.productoService = new ProductoService();
    }

    public boolean existeNomre(String nombre, int id){
        return platilloRepository.existeNombre(nombre, id);
    }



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

    public List<Platillo> obtenerPlatillos() throws Exception {

        return platilloRepository.obtenerPlatillos();
    }


    public List<Producto> obtenerIngredientes() throws Exception{
        return productoRepository.buscarPorTipoProducto(TipoProducto.SOLO_INVENTARIO);
    }

      /**
     * Recupera la lista de platillos activos incluyendo su receta completa
     * y los datos detallados de cada ingrediente (Unidad de Medida, etc).
     */
    public List<Platillo> obtenerPlatillosConRecetaCompleta() throws Exception {
        return platilloRepository.obtenerPlatillosConRecetaCompleta();
    }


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

    public void calcularCostoProduccion(Platillo platillo) {
        double costoTotal = 0.0;

        if (platillo.getIngrediente() != null) {
            for (DetallePlatillo detalle : platillo.getIngrediente()) {
                costoTotal += calcularCostoIngrediente(detalle);
            }
        }

        platillo.setCostoProduccion(costoTotal);
    }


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
            /*boolean desactivado = platilloRepository.desactivarPlatillo(id);
            if (!desactivado) {
                throw new Exception("Error al desactivar el platillo asociado a una venta.");*/

           // return "Este platillo está asociado a una venta y no se puede eliminar.";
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

        for (int i = 0; i < cantidad; i++) {
            for (DetallePlatillo detalle : platillo.getIngrediente()) {
                Producto prod = detalle.getProducto();
                if (prod == null) continue;

                int idProductoIngrediente = prod.getId();
                Producto latestIng = productoService.obtenerProductoPorId(idProductoIngrediente);
                if (latestIng == null || latestIng.getUnidadMedida() == null) continue;

                if (latestIng.getUnidadMedida() == UnidadMedida.UNIDAD) {
                    int cantidadADescontar = (int) detalle.getCantidadIngrediente();
                    if (latestIng.getStockActual() >= cantidadADescontar) {
                        movimientoRepo.actualizarStockFisico(idProductoIngrediente, -cantidadADescontar);
                    }
                } else {
                    double cantidadADescontar = detalle.getCantidadIngrediente();
                    if (latestIng.getCantidad() - cantidadADescontar <= 0 && latestIng.getStockActual() > 0) {
                        movimientoRepo.actualizarStockFisico(idProductoIngrediente, -1);
                        double increment = latestIng.getCantidadDefault() - cantidadADescontar;
                        movimientoRepo.actualizarCantidadFisica(idProductoIngrediente, increment);
                    } else {
                        double descuentoReal = Math.min(latestIng.getCantidad(), cantidadADescontar);
                        movimientoRepo.actualizarCantidadFisica(idProductoIngrediente, -descuentoReal);
                    }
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
