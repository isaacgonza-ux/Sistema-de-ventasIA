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

    public void registrarGasto(Gasto gasto) throws Exception {
        if(gasto.getMonto() <=0){
            throw new Exception("El monto del gasto debe ser mayor a cero.");
        }
        gastoRepository.registrarGasto(gasto);
        auditoriaService.registrar("FINANZAS", "Gasto", "REGISTRO",
                "Gasto registrado: " + gasto.getNombre() + " - $" + String.format("%.2f", gasto.getMonto()),
                gasto.getIdUsuario());
    }

    public double obtenerTotalGastos(String periodo) {
        if(periodo == null) return 0.0;
        return gastoRepository.obtenerTotalGastos(periodo);
    }

    public List<Gasto> obtenerTodosGastos() {
        return gastoRepository.obtenerTodosGastos();
    }
}
