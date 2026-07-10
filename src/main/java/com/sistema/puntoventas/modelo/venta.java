
package com.sistema.puntoventas.modelo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class venta {
    
    private int idVenta; 
    private String fechaHora;
    private int cantidad;
    private int idUsuario;
    private double totalVenta;
    private Boolean estado;  //estado para ver si esta valida la venta o no (true si, false no)
    private String tipoPago;
    private String descripcion;
    


}
