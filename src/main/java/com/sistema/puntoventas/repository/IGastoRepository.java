package com.sistema.puntoventas.repository;

import com.sistema.puntoventas.modelo.Gasto;
import java.util.List;

public interface IGastoRepository {
    void registrarGasto(Gasto gasto);
    double obtenerTotalGastos(String periodo);
    List<Gasto> obtenerTodosGastos();
    List<Gasto> obtenerUltimosGastos(int limite);
}
