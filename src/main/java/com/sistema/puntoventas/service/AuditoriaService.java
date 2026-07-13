package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.AuditoriaEvento;
import com.sistema.puntoventas.repository.impl.AuditoriaRepositoryImpl;

/**
 * Servicio encargado de registrar eventos de auditoría en el sistema.
 * <p>
 * Proporciona métodos simplificados para registrar eventos sin necesidad de crear
 * manualmente objetos {@link AuditoriaEvento}. La fecha del evento se asigna
 * automáticamente desde la base de datos.
 * </p>
 */
public class AuditoriaService {

	private final AuditoriaRepositoryImpl auditoriaRepository;

	/**
	 * Inicializa el servicio con el repositorio de auditoría por defecto.
	 */
	public AuditoriaService() {
		this.auditoriaRepository = new AuditoriaRepositoryImpl();
	}

	/**
	 * Registra un evento de auditoría completo en la base de datos.
	 *
	 * @param evento Evento a registrar. Si es nulo, retorna {@code false}.
	 * @return {@code true} si el evento se registró exitosamente.
	 */
	public boolean registrarEvento(AuditoriaEvento evento) {
		if (evento == null) {
			return false;
		}

		try {
			auditoriaRepository.registrarEvento(evento);
			return true;
		} catch (Exception e) {
			System.err.println("Error al registrar evento de auditoría: " + e.getMessage());
			return false;
		}
	}

	/**
	 * Registra un evento de auditoría sin asociarlo a un usuario específico.
	 *
	 * @param modulo  Módulo del sistema donde ocurre el evento (ej: "PRODUCTOS").
	 * @param entidad Entidad afectada (ej: "Producto", "Platillo").
	 * @param accion  Acción realizada (ej: "NUEVO INGRESO", "ACTUALIZACION").
	 * @param detalle Descripción detallada del evento.
	 * @return {@code true} si el evento se registró exitosamente.
	 */
	public boolean registrar(String modulo, String entidad, String accion, String detalle) {
		return registrar(modulo, entidad, accion, detalle, null);
	}

	/**
	 * Registra un evento de auditoría asociado a un usuario específico.
	 *
	 * @param modulo    Módulo del sistema donde ocurre el evento.
	 * @param entidad   Entidad afectada.
	 * @param accion    Acción realizada.
	 * @param detalle   Descripción detallada del evento.
	 * @param idUsuario ID del usuario que realiza la acción. Puede ser {@code null}.
	 * @return {@code true} si el evento se registró exitosamente.
	 */
	public boolean registrar(String modulo, String entidad, String accion, String detalle, Integer idUsuario) {
		AuditoriaEvento evento = new AuditoriaEvento();
		evento.setModulo(modulo);
		evento.setEntidad(entidad);
		evento.setAccion(accion);
		evento.setDetalle(detalle);
		evento.setIdUsuario(idUsuario);
		return registrarEvento(evento);
	}
}
