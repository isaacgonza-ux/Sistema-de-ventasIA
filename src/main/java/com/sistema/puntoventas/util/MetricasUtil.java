package com.sistema.puntoventas.util;

import com.sistema.puntoventas.modelo.moduloProducto.MetricasDTO;
import com.sistema.puntoventas.service.EstadisticaService;
import javafx.scene.control.Label;

public class MetricasUtil {

    public static void actualizarCards(EstadisticaService service,
                                       Label lblProductosActivos,
                                       Label lblCategoriasActivas,
                                       Label lblPlatillosActivos,
                                       Label lblBajoStock) {
        MetricasDTO metricas = service.obtenerMetricasGenerales();
        lblProductosActivos.setText(String.valueOf(metricas.getTotalPlatillos()));
        lblCategoriasActivas.setText(String.valueOf(metricas.getCategoriasActivas()));
        lblPlatillosActivos.setText(String.valueOf(metricas.getPlatillosActivos()));
        lblBajoStock.setText(metricas.getBajoStock() > 0
                ? String.valueOf(metricas.getBajoStock()) : "No hay");
    }
}
