package com.sistema.puntoventas.modelo.moduloProducto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MetricasDTO {
    private int totalPlatillos;
    private long categoriasActivas;
    private long platillosActivos;
    private long bajoStock;


}
