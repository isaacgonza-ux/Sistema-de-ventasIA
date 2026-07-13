package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.MovimientoInventario;
import com.sistema.puntoventas.modelo.TipoMovimiento;
import com.sistema.puntoventas.repository.IMovimientoRepository;
// Asumiendo que tienes esta interfaz creada
import com.sistema.puntoventas.repository.moduloProductos.IProductoRepository;
import com.sistema.puntoventas.repository.moduloProductos.IstockRepository;
import java.time.LocalDateTime;

/**
 * Servicio de negocio para la gestión de movimientos de inventario.
 * <p>
 * Coordina el registro de entradas, salidas, mermas y ajustes de stock.
 * Valida disponibilidad antes de procesar salidas, ajusta el signo de las cantidades
 * según el tipo de movimiento y genera alertas de stock crítico.
 * </p>
 */
public class InventarioService {

    private final IMovimientoRepository movimientoRepo;
    private final IProductoRepository productoRepo;
    private IstockRepository stockRepo;

    /**
     * Inicializa el servicio con los repositorios necesarios.
     *
     * @param movimientoRepo Repositorio de movimientos de inventario.
     * @param productoRepo   Repositorio de productos.
     */
    public InventarioService(IMovimientoRepository movimientoRepo, IProductoRepository productoRepo) {
        this.movimientoRepo = movimientoRepo;
        this.productoRepo = productoRepo;
    }

    /**
     * Asigna el repositorio de stock (para inyección de dependencias).
     *
     * @param stockRepo Repositorio de stock a utilizar.
     */
    public void setStockRepo(IstockRepository stockRepo) {
        this.stockRepo = stockRepo;
    }

    /**
     * Valida si hay stock suficiente de un producto para una cantidad requerida.
     *
     * @param idProducto       ID del producto a validar.
     * @param cantidadRequerida Cantidad que se necesita.
     * @return {@code true} si el stock actual es mayor o igual a la cantidad requerida.
     */
    public boolean validarDisponibilidad(int idProducto, int cantidadRequerida) {
        // Obtenemos el stock real desde la base de datos
        int stockActual = stockRepo.obtenerStockActual(idProducto);

        return stockActual >= cantidadRequerida;
    }

    /**
     * Procesa un movimiento de inventario verificando stock antes de salidas y mermas.
     * <p>
     * Si el tipo de movimiento es {@code SALIDA_VENTA} o {@code MERMA}, valida disponibilidad
     * y convierte la cantidad a negativa. Actualiza el stock físico y registra el movimiento
     * en el historial.
     * </p>
     *
     * @param mov Movimiento a procesar. La cantidad se ajustará automáticamente según el tipo.
     * @return {@code true} si el movimiento se procesó exitosamente.
     */
    public boolean procesarMovimiento(MovimientoInventario mov) {
        try {
            // 1. Si es salida o merma, validar que no quede stock negativo
            if (mov.getTipoMovimiento() == TipoMovimiento.SALIDA_VENTA ||
                    mov.getTipoMovimiento() == TipoMovimiento.MERMA) {

                if (!validarDisponibilidad(mov.getIdProducto(), mov.getCantidad())) {
                    System.out.println("Error: Stock insuficiente para procesar la salida/merma.");
                    return false; // Evitar stock negativo
                }

                // Si es salida, la cantidad a sumar al stock debe ser negativa
                mov.setCantidad(mov.getCantidad() * -1);
            }

            // 2. Actualizar el stock en la tabla productos
            boolean stockActualizado = movimientoRepo.actualizarStockFisico(mov.getIdProducto(), mov.getCantidad());

            // 3. Registrar el movimiento en el historial (historial_inventario)
            if (stockActualizado) {
                movimientoRepo.registrarMovimiento(mov);

                // Lógica de Alertas: Después de mover el stock, se verifica si hay stock crítico
                movimientoRepo.generarAlertaStock();

                return true;
            }
            return false;

        } catch (Exception e) {
            System.err.println("Error al procesar el movimiento: " + e.getMessage());
            return false;
        }
    }

    /**
     * Registra un movimiento de inventario completo con toda la lógica de negocio.
     * <p>
     * Crea el objeto {@link MovimientoInventario}, ajusta el signo de la cantidad según
     * el tipo (ENTRADA suma, SALIDA/MERMA/AJUSTE restan), actualiza el stock físico,
     * registra en el historial y genera alertas si es necesario.
     * </p>
     *
     * @param idProducto    ID del producto afectado.
     * @param tipo          Tipo de movimiento (ENTRADA, SALIDA_VENTA, MERMA, AJUSTE).
     * @param cantidad      Cantidad a mover (siempre positiva, el servicio ajusta el signo).
     * @param motivo        Razón del movimiento.
     * @param idUsuario     ID del usuario que realiza la acción.
     * @param nombreUsuario Nombre del usuario (para mostrar en el historial).
     * @return El movimiento registrado con la fecha asignada, o {@code null} si falla.
     */
    public MovimientoInventario registrarMovimientoInventario(int idProducto, TipoMovimiento tipo,
                                                               int cantidad, String motivo, int idUsuario, String nombreUsuario) {
        try {
            // 1. Crear el movimiento CON LA FECHA ACTUAL (hora en vivo)
            MovimientoInventario movimiento = new MovimientoInventario();
            movimiento.setIdProducto(idProducto);
            movimiento.setTipoMovimiento(tipo);
            movimiento.setCantidad(cantidad);
            movimiento.setMotivo(motivo);
            movimiento.setIdUsuario(idUsuario);
            movimiento.setNombreUsuario(nombreUsuario);
            movimiento.setFecha(LocalDateTime.now());

            // Obtener el nombre del producto
            if (productoRepo != null) {
                com.sistema.puntoventas.modelo.moduloProducto.Producto producto = productoRepo.obtenerProductoPorId(idProducto);
                if (producto != null) {
                    movimiento.setNombreProducto(producto.getNombre());
                }
            }

            // 2. Ajustar el signo de la cantidad según el tipo de movimiento
            // ENTRADA: suma (+), SALIDA_VENTA/MERMA/AJUSTE: resta (-)
            if (tipo == TipoMovimiento.SALIDA_VENTA || tipo == TipoMovimiento.MERMA || tipo == TipoMovimiento.AJUSTE) {
                movimiento.setCantidad(cantidad * -1);
            }

            // 3. Actualizar el stock físico en la BD
            int cambioStock = movimiento.getCantidad(); // Ya con el signo correcto
            boolean stockActualizado = movimientoRepo.actualizarStockFisico(idProducto, cambioStock);

            if (!stockActualizado) {
                System.err.println("Error: No se pudo actualizar el stock.");
                return null;
            }

            // 4. Registrar el movimiento en el historial
            boolean registrado = movimientoRepo.registrarMovimiento(movimiento);

            if (!registrado) {
                System.err.println("Error: No se pudo registrar el movimiento.");
                return null;
            }

            // 5. Generar alertas de stock si es necesario
            movimientoRepo.generarAlertaStock();

            // 6. Retornar el movimiento creado (con la fecha) para que el controller lo muestre en la tabla
            return movimiento;

        } catch (Exception e) {
            System.err.println("Error al registrar movimiento de inventario: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
