package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.moduloProducto.*;
import com.sistema.puntoventas.repository.moduloProductos.ICategoriaRepository;
import com.sistema.puntoventas.repository.moduloProductos.IProductoRepository;
import com.sistema.puntoventas.repository.moduloProductos.IstockRepository;
import com.sistema.puntoventas.repository.impl.ProductoRepositoryImpl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Servicio de negocio para la gestión de productos y categorías.
 * <p>
 * Coordina las operaciones CRUD de productos y categorías, valida reglas de negocio
 * (margen mínimo de ganancia, unicidad de nombre, stock mínimo) y registra cada
 * evento relevante en el sistema de auditoría.
 * </p>
 */
public class ProductoService {

    private IProductoRepository productoRepository;
    private ICategoriaRepository categoriaRepository;
    private IstockRepository stockRepository;
    private AuditoriaService auditoriaService;
    private ProductoRepositoryImpl productoRepositoryImpl;

    /**
     * Inicializa el servicio con las implementaciones por defecto de los repositorios y auditoría.
     */
    public ProductoService() {
        this.productoRepository = new ProductoRepositoryImpl();
        this.categoriaRepository = new ProductoRepositoryImpl();
        this.stockRepository = new ProductoRepositoryImpl();
        this.auditoriaService = new AuditoriaService();
    }

    /**
     * Registra un nuevo producto en el sistema después de validar todas las reglas de negocio.
     * <p>
     * Valida campos obligatorios, stock, categoría, nombre único, margen mínimo de ganancia
     * (10%) y unidad de medida. Si el tipo es {@code SOLO_INVENTARIO}, fuerza precio de venta a 0.
     * Registra evento de auditoría {@code NUEVO INGRESO} al completarse exitosamente.
     * </p>
     *
     * @param producto Producto a registrar. No debe ser nulo.
     * @throws Exception si el producto es nulo, tiene campos inválidos, el nombre ya existe,
     *                   el margen de ganancia es menor al 10%, o falla el guardado en base de datos.
     */
    public void registrarProducto(Producto producto) throws Exception{

        if (producto == null){
            throw new Exception("El producto no puede ser nulo");
        }

        UnidadMedida unidad = producto.getUnidadMedida();

        if (producto.getNombre() == null || producto.getNombre().trim().isEmpty()) {
            throw new Exception("El nombre del producto es obligatorio.");
        }

        if(producto.getPrecioCompra() <= 0){
            throw new Exception("El precio de compra debe ser mayor a cero") ;
        }

        if(unidad == UnidadMedida.GRAMOS || unidad == UnidadMedida.MILILITROS){
            if(producto.getCantidad() <= 0){
                throw new Exception("La cantidad debe ser mayor a cero para unidades de medida en gramos o mililitros.");
            }
        }

        if(producto.getStockActual() <= 0 ){
            throw new Exception("El stock actual debe ser mayor a cero") ;
        }

        if(producto.getStockMinimo() <= 0){
            throw new Exception("El stock mínimo debe ser mayor a cero") ;
        }

        if(producto.getCategoria() == null){
            throw new Exception("El producto debe tener una categoría asignada") ;
        }



        List<Producto> nombreproducto = productoRepository.obtenerProductoPorNombre(producto.getNombre().trim());
        if (!nombreproducto.isEmpty()) {
            for (Producto p : nombreproducto) {
                if (p.getNombre().equalsIgnoreCase(producto.getNombre().trim())) {
                    throw new Exception("Ya existe un registro con el nombre '" + producto.getNombre());
                }
            }
        }





        // Validación de margen (Mínimo 10% de ganancia)
        double precioMinimoVenta = producto.getPrecioCompra() * 1.10;

        if(producto.getTipoProducto() == TipoProducto.SOLO_INVENTARIO){
            producto.setPrecioVenta(0.0) ; // Forzamos a que el precio de venta sea 0 para productos que solo son de inventario
        } else if (producto.getPrecioVenta() < precioMinimoVenta) {
            throw new Exception("Protección de Margen: El precio de venta debe ser al menos un 10% mayor al precio de compra.");

        }




        if (producto.getUnidadMedida() == null) {
            throw new Exception("Debe asignar una Unidad de Medida al producto.");
        }



        boolean guardado = productoRepository.registrarProducto(producto);
        System.out.println("Producto registrado "+producto.getNombre());

        if (!guardado) {
            throw new Exception("Error interno: No se pudo guardar el producto en la base de datos.");
        }

        boolean auditoriaRegistrada = auditoriaService.registrar("PRODUCTOS", "Producto", "NUEVO INGRESO", "Se agregó el producto: " + producto.getNombre());
        if (!auditoriaRegistrada) {
            System.err.println("El producto se registro, pero no se pudo guardar el evento de auditoria.");
        }
        System.out.println("Evento registrado NUEVO INGRESO para el producto: " + producto.getNombre());

    }


    /**
     * Obtiene la lista completa de productos registrados en el sistema.
     *
     * @return Lista de productos. Nunca es nula.
     */
    public List<Producto> obtenerProductos() {
        return productoRepository.obtenerProductos();
    }

    /**
     * Busca productos filtrados por su tipo (DIRECTO, PLATILLO o SOLO_INVENTARIO).
     *
     * @param tipoProducto Tipo de producto a filtrar. No debe ser nulo.
     * @return Lista de productos que coinciden con el tipo especificado.
     * @throws Exception si el tipo de producto es nulo.
     */
    public List<Producto> buscarPorTipoProducto(TipoProducto tipoProducto) throws Exception {
        if (tipoProducto == null) {
            throw new Exception("Debe seleccionar un tipo de producto.");
        }

        return productoRepository.buscarPorTipoProducto(tipoProducto);
    }

    /**
     * Actualiza los datos de un producto existente en el sistema.
     * <p>
     * Valida nombre único, precio de compra y unidad de medida antes de persistir.
     * Registra evento de auditoría {@code ACTUALIZACION} al completarse exitosamente.
     * </p>
     *
     * @param producto Producto con los datos actualizados. No debe ser nulo.
     * @return {@code true} si la actualización fue exitosa.
     * @throws Exception si el producto es nulo, tiene campos inválidos, el nombre ya existe
     *                   en otro registro, o falla la operación en base de datos.
     */
    public boolean actualizarProducto(Producto producto) throws Exception{
        if (producto == null){
            throw new Exception("El producto no puede ser nulo");
        }

        if (producto.getNombre() == null || producto.getNombre().trim().isEmpty()) {
            throw new Exception("El nombre del producto es obligatorio.");
        }

        if(productoRepository.existeNombre(producto.getNombre(), producto.getId())){
            throw new Exception("Ya existe un producto con el nombre '" + producto.getNombre() + "'.");
        }


        if(producto.getPrecioCompra() <= 0){
            return false;
        }

        if (producto.getUnidadMedida() == null) {
            throw new Exception("Debe asignar una Unidad de Medida al producto.");
        }

        boolean actualizar = productoRepository.actualizarProducto(producto);

        if(!actualizar){
            throw new Exception("Error al actualizar el producto. Verifique que el producto exista y que los datos sean correctos.");
        }
        boolean auditoriaRegistrada = auditoriaService.registrar("PRODUCTOS", "Producto", "ACTUALIZACION", "Se actualizo el producto: " + producto.getNombre());
        if (!auditoriaRegistrada) {
            throw new Exception("El producto se actualizo, pero no se pudo guardar el evento de auditoria.");
        }
        System.out.println("Evento registrado ACTUALIZACION para el producto: " + producto.getNombre());

        return actualizar;
    }

    /**
     * Elimina o desactiva un producto según sus asociaciones en el sistema.
     * <p>
     * Si el producto está asociado a ventas o platillos, se desactiva en lugar de eliminarse
     * para mantener la integridad referencial. Si no tiene asociaciones, se elimina permanentemente.
     * Registra evento de auditoría {@code ELIMINACION} en caso de eliminación física.
     * </p>
     *
     * @param id ID del producto a eliminar. Debe ser mayor a 0.
     * @return Mensaje descriptivo del resultado: "ELIMINADO" o indicando que fue desactivado.
     * @throws Exception si el ID es inválido, el producto no existe, o falla la operación.
     */
    public String  eliminarProducto(int id) throws Exception{

        if (id <= 0) {
            throw new Exception("ID de producto no válido.");
        }

        Producto producto = productoRepository.obtenerProductoPorId(id);
        if(producto == null){
            throw new Exception("El producto no existe");
        }

        boolean dependencia = productoRepository.estaAsociadoVentaOPlatillo(id);
        if(dependencia){
            boolean desactivado = productoRepository.desactivarProducto(id);
            if(!desactivado){
                throw new Exception("Error al desactivar");
            }
            return "Este producto esta asociado a venta o platillo y fue desactivado";

        }else{

            boolean eliminado = productoRepository.eliminarProducto(id);
            if (!eliminado) {
                throw new Exception("Error al intentar eliminar el producto permanentemente.");
            }

            boolean auditoriaRegistrada = auditoriaService.registrar("PRODUCTOS", "Producto", "ELIMINACION", "Se eliminó el producto: " + producto.getNombre());
            if (!auditoriaRegistrada) {
                throw new Exception("El producto se elimino, pero no se pudo guardar el evento de auditoria.");
            }
            System.out.println("Evento registrado ELIMINACION para el producto: " + producto.getNombre());

            System.out.println("El producto no tenía asociaciones y fue ELIMINADO de la base de datos.");
            return "ELIMINADO";
        }

    }


    /**
     * Verifica si ya existe un producto con el nombre especificado, excluyendo un ID dado.
     *
     * @param nombre Nombre a validar. Se compara sin considerar mayúsculas/minúsculas.
     * @param id      ID del producto a excluir de la búsqueda (para edición). Usar 0 para registro nuevo.
     * @return {@code true} si el nombre ya está registrado en otro producto.
     */
    public boolean existeNombre(String nombre, int id){
        return productoRepository.existeNombre(nombre, id);
    }

    /**
     * Obtiene los productos con stock por debajo del mínimo configurado, ordenados de menor a mayor.
     *
     * @return Lista de productos en estado crítico. Nunca es nula.
     */
    public List<Producto>obtenerStockCritico(){
        List<Producto> stockCritico = stockRepository.obtenerStockCritico();

        if(stockCritico == null){
            return new ArrayList<>();

        }

        stockCritico.sort(Comparator.comparingDouble(Producto::getStockActual));
        return stockCritico;
    }


    /**
     * Obtiene el stock actual de un producto por su ID.
     *
     * @param id ID del producto. Debe ser mayor a 0.
     * @return Cantidad actual en stock del producto.
     * @throws Exception si el ID es inválido.
     */
    public int obtenerStockActual(int id) throws Exception {
        if (id <= 0) {
            throw new Exception("ID de producto no válido.");
        }

        return stockRepository.obtenerStockActual(id);
    }

    /**
     * Obtiene un producto por su identificador único.
     *
     * @param id ID del producto a buscar.
     * @return El producto encontrado, o {@code null} si no existe.
     */
    public Producto obtenerProductoPorId(int id) {
        return productoRepository.obtenerProductoPorId(id);
    }


    /**
     * Verifica si existe una categoría con el nombre especificado.
     *
     * @param nombreCategoria Nombre de la categoría a buscar. No debe ser nulo ni vacío.
     * @return {@code true} si la categoría existe en el sistema.
     * @throws Exception si el nombre es nulo o está vacío.
     */
    public boolean existeCategoria(String nombreCategoria) throws Exception {
        if (nombreCategoria == null || nombreCategoria.trim().isEmpty()) {
            throw new Exception("No existe categoria");
        }

        return categoriaRepository.existeCategoria(nombreCategoria.trim());
    }

    /**
     * Registra una nueva categoría en el sistema después de validar campos obligatorios.
     * <p>
     * Valida nombre único y no vacío. Registra evento de auditoría {@code NUEVO INGRESO}
     * al completarse exitosamente.
     * </p>
     *
     * @param categoria Categoría a registrar. No debe ser nula.
     * @throws Exception si la categoría es nula, el nombre es vacío, ya existe, o falla el guardado.
     */
    public void registrarCategoria(Categoria categoria) throws Exception {
        if (categoria == null) {
            throw new Exception("La categoría no puede ser nula.");
        }

        String nombre = categoria.getNombreCategoria();
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new Exception("El nombre de la categoría es obligatorio.");
        }

        categoria.setNombreCategoria(nombre.trim());
        if (categoria.getDescripcion() != null) {
            categoria.setDescripcion(categoria.getDescripcion().trim());
        }

        if (categoriaRepository.existeCategoria(categoria.getNombreCategoria())) {
            throw new Exception("La categoría ya existe.");
        }

        boolean registrada = categoriaRepository.registrarCategoria(categoria);
        System.out.println("Categoría registrada: " + categoria.getNombreCategoria());
        if (!registrada) {
            throw new Exception("No se pudo registrar la categoría.");
        }

        boolean auditoriaRegistrada = auditoriaService.registrar("CATEGORIAS", "Categoria", "NUEVO INGRESO", "Se ingreso la categoria: " + categoria.getNombreCategoria());
        if (!auditoriaRegistrada) {
            throw new Exception("La categoria se registro, pero no se pudo guardar el evento de auditoria.");
        }
        System.out.println("Evento registrado NUEVO INGRESO para la categoria: " + categoria.getNombreCategoria());
    }


    //-----------------------------------------------------------------------------------------------------------------


    /**
     * Actualiza los datos de una categoría existente.
     * <p>
     * Valida ID y nombre obligatorio. Registra evento de auditoría {@code ACTUALIZACION}
     * al completarse exitosamente.
     * </p>
     *
     * @param categoria Categoría con los datos actualizados. ID y nombre son obligatorios.
     * @return {@code true} si la actualización fue exitosa.
     * @throws Exception si la categoría es inválida, el nombre es vacío, o falla la operación.
     */
    public boolean actualizarCategoria(Categoria categoria) throws Exception {
        if (categoria == null || categoria.getId() <= 0) {
            throw new Exception("Categoria no valida.");
        }

        String nombre = categoria.getNombreCategoria();
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new Exception("El nombre de la categoria es obligatorio.");
        }

        categoria.setNombreCategoria(nombre.trim());
        if (categoria.getDescripcion() != null) {
            categoria.setDescripcion(categoria.getDescripcion().trim());
        }

        boolean actualizada = categoriaRepository.actualizarCategoria(categoria);
        if (!actualizada) {
            throw new Exception("No se pudo actualizar la categoria.");
        }

        boolean auditoriaRegistrada = auditoriaService.registrar("CATEGORIAS", "Categoria", "ACTUALIZACION", "Se actualizo la categoria: " + categoria.getNombreCategoria());
        if (!auditoriaRegistrada) {
            throw new Exception("La categoria se actualizo, pero no se pudo guardar el evento de auditoria.");
        }
        System.out.println("Evento registrado ACTUALIZACION para la categoria: " + categoria.getNombreCategoria());

        return true;
    }

    /**
     * Obtiene la lista completa de categorías registradas en el sistema.
     *
     * @return Lista de categorías. Nunca es nula (retorna lista vacía si no hay registros).
     * @throws Exception si ocurre un error al acceder a la base de datos.
     */
    public List<Categoria> obtenerCategorias() throws Exception {
        List<Categoria> categorias = categoriaRepository.obtenerCategorias();


        if(categorias == null){
            System.out.println("No hay categorias");
            return new ArrayList<>();

        }
        return categorias;
    }

    /**
     * Elimina una categoría del sistema si no tiene productos o platillos asociados.
     * <p>
     * Registra evento de auditoría {@code ELIMINACION} al completarse exitosamente.
     * </p>
     *
     * @param id ID de la categoría a eliminar. Debe ser mayor a 0.
     * @return {@code true} si la eliminación fue exitosa.
     * @throws Exception si el ID es inválido, la categoría tiene productos asociados,
     *                   no existe, o falla la operación.
     */
    public boolean eliminarCategoria(int id) throws Exception {
        String idCategoria = "ID " + id;
        if (id <= 0) {
            throw new Exception("ID de categoría no válido.");
        }

        boolean categoriaEnUso = categoriaRepository.tieneProductosAsociados(id);

        if(categoriaEnUso){
            throw new Exception("No se puede eliminar la categoria");
        }

        boolean eliminada = categoriaRepository.eliminarCategoria(id);
        System.out.println("Intentando eliminar categoria: " + idCategoria);

        if (!eliminada) {
            throw new Exception("No se pudo eliminar la categoría porque está asociada a un producto o platillo, no existe o hubo un error.");
        }
        boolean auditoriaRegistrada = auditoriaService.registrar("CATEGORIAS", "Categoria", "ELIMINACION", "Se elimino la categoria: " + idCategoria);
        if (!auditoriaRegistrada) {
            throw new Exception("La categoria se elimino, pero no se pudo guardar el evento de auditoria.");
        }
        System.out.println("Evento registrado ELIMINACION para la categoria: " + idCategoria);




        return true;
    }


    /**
     * Calcula las métricas generales del inventario de productos.
     * <p>
     * Retorna un {@link MetricasDTO} con: total de productos, productos en stock crítico,
     * productos por tipo y cantidad de categorías con al menos un producto asociado.
     * </p>
     *
     * @return DTO con las métricas calculadas.
     * @throws Exception si ocurre un error al obtener los productos.
     */
    public MetricasDTO calcularMetricas() throws Exception {
        List<Producto> lista = obtenerProductos();

        return new MetricasDTO(
                lista.size(),
                lista.stream().filter(p -> p.getStockActual() <= p.getStockMinimo()).count(),
                lista.stream().filter(p -> p.getTipoProducto() != null && (
                        p.getTipoProducto() == TipoProducto.DIRECTO ||
                                p.getTipoProducto() == TipoProducto.PLATILLO ||
                                p.getTipoProducto() == TipoProducto.SOLO_INVENTARIO
                )).count(),
                lista.stream().filter(p -> p.getCategoria() != null).map(p -> p.getCategoria().getId()).distinct().count()
        );
    }


    /**
     * Obtiene los nombres de los productos que se encuentran en estado de stock crítico.
     *
     * @return Lista de nombres de productos con stock bajo el mínimo.
     */
    public List<String> obtenerNombreStockCritico(){
        return stockRepository.obtenerNombreStockCritico();
    }

    /**
     * Cuenta la cantidad de productos que se encuentran por debajo del stock mínimo.
     *
     * @return Número de productos en estado crítico.
     */
    public int contarProductosStockMinimo(){
        List<String> nombres = stockRepository.obtenerNombreStockCritico();
        return nombres.size();
    }

}
