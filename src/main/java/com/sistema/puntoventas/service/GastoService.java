package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.AuditoriaEvento;
import com.sistema.puntoventas.modelo.Gasto;
import com.sistema.puntoventas.repository.IGastoRepository;
import com.sistema.puntoventas.repository.impl.GastoRepositoryImpl;
import java.util.List;

public class GastoService {

    private final IGastoRepository gastoRepository;
    private final AuditoriaService auditoriaService;

    public GastoService() {
        this.gastoRepository = new GastoRepositoryImpl();
        this.auditoriaService = new AuditoriaService();
    }

    public GastoService(IGastoRepository gastoRepository, AuditoriaService auditoriaService) {
        this.gastoRepository = gastoRepository;
        this.auditoriaService = auditoriaService;
    }

    public void registrarGasto(Gasto gasto) {
        gastoRepository.registrarGasto(gasto);
        auditoriaService.registrar("FINANZAS", "Gasto", "REGISTRO",
                "Gasto registrado: " + gasto.getNombre() + " - $" + String.format("%.2f", gasto.getMonto()),
                gasto.getIdUsuario());
    }

    public double obtenerTotalGastos(String periodo) {
        return gastoRepository.obtenerTotalGastos(periodo);
    }

    public List<Gasto> obtenerTodosGastos() {
        return gastoRepository.obtenerTodosGastos();
    }
}
