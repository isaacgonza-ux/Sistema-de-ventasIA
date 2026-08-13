package com.sistema.puntoventas.service.hilo;

import com.sistema.puntoventas.modelo.moduloProducto.Platillo;
import com.sistema.puntoventas.service.PlatilloService;
import javafx.concurrent.Service;
import javafx.concurrent.Task;

import java.util.List;

public class PlatilloTask {

    private final PlatilloService platilloService;

    public PlatilloTask(PlatilloService platilloService){this.platilloService = platilloService;}

    public Service<List<Platillo>> obtenerPlatillos(){
        return new Service<List<Platillo>>() {
            @Override
            protected Task<List<Platillo>> createTask(){
                return new Task<List<Platillo>>() {
                    @Override
                    protected List<Platillo> call() throws Exception {
                        System.out.println("Obteniendo platillos en segundo plano..." + Thread.currentThread().getName());
                        return platilloService.obtenerPlatillos();
                    }
                };
            }
        };
    }


    public Service<List<Platillo>> obtenerPlatillosConRecetaCompleta(){
        return new Service<List<Platillo>>(){
            @Override
            protected Task<List<Platillo>> createTask(){
                return new Task<List<Platillo>>(){
                    @Override
                    protected List<Platillo> call() throws Exception {
                        System.out.println("Obteniendo platillos con receta completa en segundo plano..." + Thread.currentThread().getName());
                        return platilloService.obtenerPlatillosConRecetaCompleta();
                    }
                };
            }
        };
    }
}
