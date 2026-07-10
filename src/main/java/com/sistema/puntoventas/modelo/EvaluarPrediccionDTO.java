package com.sistema.puntoventas.modelo;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class EvaluarPrediccionDTO {
    private int id;
    private int idProducto;
    private String fechaPrediccion;
    private String fechaObjetivo;
    private int cantidadPredicha;
    private int cantidadReal;
    private int precision;
}
