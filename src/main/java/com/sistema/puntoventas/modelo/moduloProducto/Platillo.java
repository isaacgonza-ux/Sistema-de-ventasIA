package com.sistema.puntoventas.modelo.moduloProducto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Platillo {
    private int id;
    private String nombre;
    private List<DetallePlatillo> ingrediente;
    private Categoria categoria;
    private double precio;
    private boolean estado;
    private double costoProduccion;
    private int stockActual;
    private TipoProducto tipoProducto;
    private int fabricables;
    private int fabricados;


}
