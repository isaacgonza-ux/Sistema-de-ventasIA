package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.Role;
import com.sistema.puntoventas.modelo.Usuario;
import com.sistema.puntoventas.modelo.venta;
import com.sistema.puntoventas.repository.IUsuarioRepository;
import com.sistema.puntoventas.repository.impl.UsuarioRepositoryImpl;
import com.sistema.puntoventas.repository.impl.VentaRepositoryimpl;
import com.sistema.puntoventas.util.PasswordHasher;

import java.util.List;

/**
 * Servicio de negocio para la gestión de usuarios del sistema.
 * <p>
 * Coordina operaciones CRUD de usuarios, validación de campos obligatorios (RUT chileno,
 * teléfono), encriptación de contraseñas, inicio de sesión y control de acceso.
 * Registra eventos de auditoría en cada operación relevante.
 * </p>
 */
public class UsuarioService {
    private IUsuarioRepository usuarioRepository;
    private AuditoriaService auditoriaService;
    private VentaRepositoryimpl ventaRepository;

    /**
     * Inicializa el servicio con las implementaciones por defecto.
     */
    public UsuarioService(){
        this.usuarioRepository = new UsuarioRepositoryImpl();
        this.auditoriaService = new AuditoriaService();
        this.ventaRepository = new VentaRepositoryimpl();
    }

    /**
     * Constructor para inyección de dependencias en pruebas unitarias.
     *
     * @param usuarioRepository Repositorio de usuarios.
     * @param auditoriaService  Servicio de auditoría.
     * @param ventaRepository   Repositorio de ventas.
     */
    public UsuarioService(IUsuarioRepository usuarioRepository, AuditoriaService auditoriaService, VentaRepositoryimpl ventaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
        this.ventaRepository = ventaRepository;
    }



    /**
     * Valida todos los campos obligatorios de un usuario: nombre, apellido, RUT (formato chileno),
     * contraseña y teléfono (opcional, pero si se ingresa debe tener 9 dígitos).
     *
     * @param usuario Usuario a validar.
     * @return {@code "OK"} si la validación es exitosa, o un mensaje descriptivo del error.
     */
    private String validarCamposObligatorios(Usuario usuario) {
        if (usuario == null) {
            return "El usuario no puede ser nulo.";
        }
        if (usuario.getNombre() == null || usuario.getNombre().trim().isEmpty()) {
            return "El nombre del usuario es obligatorio.";
        }
        if (usuario.getApellido() == null || usuario.getApellido().trim().isEmpty()) {
            return "El apellido del usuario es obligatorio.";
        }

        // --- VALIDACIÓN DE RUT ---
        if (usuario.getRut() == null || usuario.getRut().trim().isEmpty()) {
            return "El RUT del usuario es obligatorio.";
        }

        // Expresión regular para RUT Chileno válido (Acepta: 12345678-9, 12.345.678-K, 9.876.543-2, etc.)
        String regexRut = "^(\\d{1,2}\\.\\d{3}\\.\\d{3}|\\d{7,8})-[0-9kK]$";
        if (!usuario.getRut().trim().matches(regexRut)) {
            return "El formato del RUT no es válido. Debe incluir guion (ej: 12345678-9 o 12.345.678-9).";
        }

        if (usuario.getContraseña() == null || usuario.getContraseña().trim().isEmpty()) {
            return "La contraseña del usuario es obligatoria.";
        }

        // --- VALIDACIÓN DE TELÉFONO ---
        if (usuario.getTelefono() != null && !usuario.getTelefono().trim().isEmpty()) {
            String telefonoLimpio = usuario.getTelefono().trim();
            // Verifica que contenga exactamente 9 dígitos numéricos
            if (!telefonoLimpio.matches("^\\d{9}$")) {
                return "El número de teléfono debe contener exactamente 9 dígitos numéricos.";
            }
        }

        return "OK";
    }

    /**
     * Registra un nuevo usuario en el sistema.
     * <p>
     * Valida campos obligatorios, verifica que el RUT no exista previamente,
     * encripta la contraseña y registra evento de auditoría {@code Registro}.
     * </p>
     *
     * @param usuario Usuario a registrar. No debe ser nulo.
     * @return Mensaje descriptivo del resultado de la operación.
     */
    public String registrarNuevoUsuario(Usuario usuario) {
        String validacion = validarCamposObligatorios(usuario);
        if (!validacion.equals("OK")) {
            return validacion;
        }

        Usuario existente = usuarioRepository.obtenerUsuarioPorRut(usuario.getRut().trim());
        if (existente != null) {
            return "El RUT ingresado ya está registrado en el sistema.";
        }

        String passwordPlano = usuario.getContraseña();
        String passwordHash = PasswordHasher.hash(passwordPlano);
        usuario.setContraseña(passwordHash);

        boolean registrado = usuarioRepository.registrarUsuario(usuario);

        if (registrado) {
            boolean auditoriaRegistrada = auditoriaService.registrar("Usuarios", "Usuario", "Registro", "Se registró un nuevo usuario: " + usuario.getNombre());
            if (!auditoriaRegistrada) {
                System.out.println("El usuario se registró, pero no se pudo guardar el evento de auditoria.");
            }
            return "Usuario registrado exitosamente";
        }

        return "Error: No se pudo registrar el usuario en el Repositorio.";
    }

    /**
     * Actualiza los datos de un usuario existente.
     * <p>
     * Valida RUT único (excluyendo el usuario actual), encripta la contraseña solo si cambió,
     * y registra evento de auditoría {@code Actualización}.
     * </p>
     *
     * @param usuario Usuario con los datos actualizados.
     * @return Mensaje descriptivo del resultado de la operación.
     */
    public String actualizarUsuario(Usuario usuario) {
        if (usuario == null || usuario.getRut() == null || usuario.getRut().trim().isEmpty()) {
            return "El RUT es obligatorio para actualizar";
        }

        Usuario existente = usuarioRepository.obtenerUsuarioPorRut(usuario.getRut().trim());
        if (existente != null && existente.getId() != usuario.getId()) {
            return "El RUT ingresado ya está registrado por otro usuario.";
        }

        if (existente == null) {
            existente = usuarioRepository.obtenerUsuarioPorId(usuario.getId());
        }

        String password = usuario.getContraseña();
        if (password != null && !password.trim().isEmpty()) {
            usuario.setContraseña(PasswordHasher.hash(password));
        }

        boolean actualizado = usuarioRepository.actualizarUsuario(usuario);

        if (actualizado) {
            auditoriaService.registrar("Usuarios", "Usuario", "Actualización", "Se actualizó el usuario con RUT: " + usuario.getRut());
            return "Usuario actualizado exitosamente";
        }

        return "Error: No se pudo actualizar el usuario.";
    }

    /**
     * Valida las credenciales de un usuario y permite el inicio de sesión.
     * <p>
     * Encripta la contraseña proporcionada y la compara con la almacenada.
     * Verifica que el usuario esté activo antes de permitir el acceso.
     * </p>
     *
     * @param rut        RUT del usuario.
     * @param contraseña Contraseña en texto plano.
     * @return El usuario autenticado si las credenciales son correctas.
     * @throws Exception si las credenciales son incorrectas o el usuario está inactivo.
     */
    public Usuario iniciarSesion(String rut, String contraseña) throws Exception {
        if (rut == null || rut.trim().isEmpty() || contraseña == null || contraseña.trim().isEmpty()) {
            throw new Exception("El rut o contraseña son obligatorios");
        }

        Usuario usuario = usuarioRepository.iniciarSesion(rut);

        if (usuario == null || !PasswordHasher.verificar(contraseña, usuario.getContraseña())) {
            throw new Exception("El rut o contraseña son incorrectos");
        }

        if (!usuario.getEstado()) {
            throw new Exception("El usuario se encuentra inactivo, no puede iniciar sesión");
        }

        return usuario;
    }


    /**
     * Verifica si la contraseña proporcionada coincide con la de algún usuario ADMIN activo.
     *
     * @param passwordPlano Contraseña en texto plano a verificar.
     * @return true si coincide con algún admin activo.
     */

    public boolean verificarContrasenaAdmin(String passwordPlano){
        List<Usuario> usuarios = usuarioRepository.obtenerUsuarios();
        for(Usuario usuario: usuarios){
            if(usuario.getRol() == Role.ADMIN && PasswordHasher.verificar(passwordPlano, usuario.getContraseña())){
                System.out.println("Contraseña de administrador verificada correctamente.");
                return true;
            }
        }
        System.err.println("Contraseña de administrador no verificada.");
        return false;
    }

    /**
     * Obtiene la lista completa de usuarios registrados en el sistema.
     *
     * @return Lista de usuarios. Nunca es nula.
     */
    public List<Usuario> obtenerUsuarios() {
        return usuarioRepository.obtenerUsuarios();
    }

    /**
     * Obtiene un usuario por su identificador único.
     *
     * @param id ID del usuario a buscar.
     * @return El usuario encontrado, o {@code null} si no existe.
     */
    public Usuario obtenerUsuarioPorId(int id) {
        return usuarioRepository.obtenerUsuarioPorId(id);
    }

    /**
     * Obtiene un usuario por su RUT.
     *
     * @param rut RUT del usuario a buscar. No debe ser nulo ni vacío.
     * @return El usuario encontrado, o {@code null} si no existe o el RUT es inválido.
     */
    public Usuario obtenerUsuarioPorRut(String rut) {
        if (rut == null || rut.isEmpty()) {
            return null;
        }
        return usuarioRepository.obtenerUsuarioPorRut(rut);
    }

    /**
     * Elimina permanentemente un usuario del sistema si no tiene ventas asociadas.
     * <p>
     * Verifica que el usuario no tenga ventas registradas antes de eliminarlo.
     * Registra evento de auditoría {@code Eliminación} al completarse exitosamente.
     * </p>
     *
     * @param rut RUT del usuario a eliminar.
     * @return El usuario eliminado, o {@code null} si no existe, tiene ventas asociadas,
     *         o el RUT es inválido.
     */
    public Usuario eliminarUsuario(String rut) {
        if (rut == null || rut.isEmpty()) {
            return null;
        }

        Usuario usuario = usuarioRepository.obtenerUsuarioPorRut(rut);
        if (usuario == null) {
            return null;
        }

        List<venta> ventas = ventaRepository.obtenerVentas();
        for (venta v : ventas) {
            if (v.getIdUsuario() == usuario.getId()) {
                System.out.println("El usuario tiene ventas asociadas y no puede ser eliminado.");
                return null;
            }
        }

        Usuario usuarioEliminado = usuarioRepository.eliminarUsuario(rut);
        if (usuarioEliminado != null) {
            boolean auditoriaRegistrada = auditoriaService.registrar("Usuarios", "Usuario", "Eliminación", "Se eliminó un nuevo usuario: " + usuarioEliminado.getNombre());
            if (!auditoriaRegistrada) {
                System.out.println("El usuario se eliminó, pero no se pudo guardar el evento de auditoria.");
            }
            System.out.println("Evento registrado Eliminación para el usuario.");
        }
        return usuarioEliminado;
    }

    /**
     * Desactiva un usuario sin eliminarlo del sistema.
     * <p>
     * Un usuario desactivado no puede iniciar sesión pero mantiene su historial de ventas.
     * </p>
     *
     * @param id ID del usuario a desactivar. Debe ser mayor a 0.
     * @return {@code true} si la desactivación fue exitosa.
     * @throws Exception si el ID es 0.
     */
    public boolean desactivarUsuario(int id) throws Exception{
        if(id == 0){
            throw new Exception("El ID del usuario es obligatorio");
        }
        return usuarioRepository.desactivarUsuario(id);
    }

    /**
     * Asigna un repositorio de usuarios personalizado (para pruebas).
     *
     * @param usuarioRepository Repositorio a utilizar.
     */
    public void setUsuarioRepository(IUsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Asigna un servicio de auditoría personalizado (para pruebas).
     *
     * @param auditoriaService Servicio de auditoría a utilizar.
     */
    public void setAuditoriaService(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }
}
