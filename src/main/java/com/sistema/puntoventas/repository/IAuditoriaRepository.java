package com.sistema.puntoventas.repository;

import com.sistema.puntoventas.modelo.AuditoriaEvento;
import java.util.List;

/**
 * Contrato de persistencia para eventos de auditoría.
 * <p>
 * Define las operaciones para registrar eventos de auditoría y consultar
 * los últimos eventos registrados. La tabla {@code auditoria_eventos}
 * almacena cada acción relevante del sistema con su fecha, módulo,
 * entidad afectada, acción realizada y detalle.
 * </p>
 */
public interface IAuditoriaRepository {

    /**
     * Obtiene los últimos eventos de auditoría registrados, ordenados por fecha descendente.
     *
     * @param limite Cantidad máxima de eventos a retornar.
     * @return Lista de eventos de auditoría. Nunca es nula; retorna lista vacía si no hay registros.
     */
    List<AuditoriaEvento> obtenerUltimosEventos(int limite);

    /**
     * Registra un evento de auditoría en la base de datos.
     * <p>
     * La fecha se asigna automáticamente desde la base de datos
     * ({@code datetime('now','localtime')}), no desde Java.
     * </p>
     *
     * @param auditoriaEvento Evento a registrar. Los campos {@code modulo}, {@code entidad}
     *                        {@code accion} y {@code detalle} son obligatorios.
     */
    public void registrarEvento(AuditoriaEvento auditoriaEvento);
}
