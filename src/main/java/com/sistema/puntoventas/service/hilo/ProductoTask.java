package com.sistema.puntoventas.service.hilo;


import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.service.ProductoService;
import javafx.concurrent.Service;
import javafx.concurrent.Task;

import java.util.List;

public class ProductoTask extends ProductoService {

    private ProductoService productoService;

    public ProductoTask(ProductoService productoService) {
        this.productoService = productoService;
    }


    public Service<List<Producto>> obtenerProductosService() {
        return new Service<List<Producto>>() {

            protected Task<List<Producto>> createTask () {
                return new Task() {
                    @Override
                    protected List<Producto> call() throws Exception {
                        return productoService.obtenerProductos();
                    }
                };
            }
        };
    }

}
