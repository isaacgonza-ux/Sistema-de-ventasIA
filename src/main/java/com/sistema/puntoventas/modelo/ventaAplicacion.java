package com.sistema.puntoventas.modelo;

import com.sistema.puntoventas.modelo.moduloProducto.Producto;

import java.util.List;

import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.modelo.moduloProducto.Platillo;

public class ventaAplicacion {
     
    private venta venta;
    private List<Producto> detalleVentas;
    private List<Platillo> detallePlatillos;
    private double precioUnitario;

    public ventaAplicacion() {
    }

    public ventaAplicacion(venta venta, List<Producto> detalleVentas, List<Platillo> detallePlatillos) {
        this.venta = venta;
        this.detalleVentas = detalleVentas;
        this.detallePlatillos = detallePlatillos;
    }

    public venta getVenta() {
        return venta;
    }

    public void setVenta(venta venta) {
        this.venta = venta;
    }

    public List<Producto> getDetalleVentas() {
        return detalleVentas;
    }

    public List<Platillo> getDetallePlatillos() {
        return detallePlatillos;
    }

    public void setDetallePlatillos(List<Platillo> detallePlatillos) {
        this.detallePlatillos = detallePlatillos;
    }

    /**
     * Obtiene el nombre concatenado de todos los productos y platillos en la venta.
     */
    public String getNombreProducto(){
        StringBuilder sb = new StringBuilder();
        
        if (detalleVentas != null) {
            java.util.Map<String, Integer> contados = new java.util.HashMap<>();
            for (Producto p : detalleVentas) {
                contados.merge(p.getNombre(), 1, Integer::sum);
            }
            contados.forEach((nombre, count) ->
                sb.append(nombre).append(" x").append(count).append(" - "));
        }
        
        if (detallePlatillos != null) {
            java.util.Map<String, Integer> contados = new java.util.HashMap<>();
            for (Platillo pl : detallePlatillos) {
                contados.merge(pl.getNombre(), 1, Integer::sum);
            }
            contados.forEach((nombre, count) ->
                sb.append(nombre).append(" x").append(count).append(" - "));
        }
        
        return sb.toString();
    }

    public void setDetalleVentas(List<Producto> detalleVentas) {
        this.detalleVentas = detalleVentas;
    }

    public double getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(double precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    @Override
    public String toString() {
        return "ventaAplicacion{" +
                "venta=" + venta +
                ", detalleVentas=" + detalleVentas +
                ", detallePlatillos=" + detallePlatillos +
                '}';
    }




}
