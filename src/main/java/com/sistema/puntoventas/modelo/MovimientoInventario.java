package com.sistema.puntoventas.modelo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovimientoInventario {
    private int idMovimiento;
    private int idProducto;
    private String nombreProducto; // Para mostrar el nombre del producto en el historial
    private TipoMovimiento tipoMovimiento; // Usamos el Enum
    private int cantidad;
    private LocalDateTime fecha; // Mejor que String para manejo de fechas
    private String motivo;
    private int idUsuario;
    private String nombreUsuario;


}