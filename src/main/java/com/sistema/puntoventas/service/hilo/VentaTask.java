package com.sistema.puntoventas.service.hilo;

import com.sistema.puntoventas.modelo.venta;
import com.sistema.puntoventas.modelo.ventaAplicacion;
import com.sistema.puntoventas.service.VentaService;
import javafx.concurrent.Service;
import javafx.concurrent.Task;

import java.util.ArrayList;
import java.util.List;

public class VentaTask {

    private final VentaService ventaService;

    public VentaTask(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    public Service<List<ventaAplicacion>> traerTodasLasVentas(){
        return new Service<List<ventaAplicacion>>(){
            @Override
            protected Task<List<ventaAplicacion>> createTask() {
                return new Task<List<ventaAplicacion>>() {
                    @Override
                    protected List<ventaAplicacion> call() throws Exception {
                        System.out.println("Obteniendo todas las ventas en segundo plano..." + Thread.currentThread().getName());
                        return ventaService.traerTodasLasVentas();
                    }
                };
            }
        };
    }


    public Service guardarVenta(venta v, List<Integer> idProductos){
        return new Service <Boolean>(){
            @Override
            protected Task<Boolean>createTask(){
                return new Task<Boolean>(){
                    @Override
                    protected Boolean call() throws Exception {
                        System.out.println("Guardando venta en segundo plano..." + Thread.currentThread().getName());
                        return ventaService.guardarVenta(v, idProductos);
                    }
                };
            }
        };
    }

    public Service<Boolean> subirTablaBD(ArrayList<ventaAplicacion> tabla) {
        return new Service<Boolean>() {
            @Override
            protected Task<Boolean> createTask() {
                return new Task<Boolean>() {
                    @Override
                    protected Boolean call() throws Exception {
                        System.out.println("Guardando tabla de ventas en segundo plano...");
                        return ventaService.subirTablaBD(tabla);
                    }
                };
            }
        };
    }
}
