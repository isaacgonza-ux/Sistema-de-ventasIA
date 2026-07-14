package com.sistema.puntoventas.modelo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Gasto {
    private int id;
    private String nombre;
    private double monto;
    private String fecha;
    private int idUsuario;
    private String descripcion;


}
