package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.Usuario;
import com.sistema.puntoventas.repository.SesionRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

/**
 * Servicio de gestión de sesiones persistentes para el sistema.
 * <p>
 * Administra tokens de sesión en disco para mantener al usuario autenticado
 * entre ejecuciones de la aplicación. Utiliza SHA-256 para hashear los tokens
 * y los almacena tanto en la base de datos como en un archivo local.
 * </p>
 */
public class SesionService {

    private static final String TOKEN_FILE = System.getProperty("user.home") + "/.eluney-session.token";
    private static final int TOKEN_BYTES = 32;

    private final SesionRepository sesionRepository = new SesionRepository();
    private final UsuarioService usuarioService = new UsuarioService();

    /**
     * Inicia una sesión persistente generando un token aleatorio, hasheándolo con SHA-256
     * y guardándolo tanto en la base de datos como en un archivo local en el directorio del usuario.
     *
     * @param idUsuario ID del usuario que inicia sesión.
     */
    public void iniciarSesionPersistente(int idUsuario) {
        try {
            byte[] tokenBytes = new byte[TOKEN_BYTES];
            new SecureRandom().nextBytes(tokenBytes);
            String token = HexFormat.of().formatHex(tokenBytes);

            String tokenHash = hashSHA256(token);
            String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            sesionRepository.eliminarPorUsuario(idUsuario);
            sesionRepository.guardarToken(idUsuario, tokenHash, fecha);

            Files.writeString(Paths.get(TOKEN_FILE), token);
            System.out.println("Sesión persistente guardada para usuario ID: " + idUsuario);
        } catch (Exception e) {
            System.err.println("Error al guardar sesión persistente: " + e.getMessage());
        }
    }

    /**
     * Verifica si existe una sesión persistente válida en el disco local.
     * <p>
     * Lee el token del archivo, lo hashea y busca coincidencia en la base de datos.
     * Si el token no es válido o el usuario está inactivo, elimina el archivo de sesión.
     * </p>
     *
     * @return El usuario autenticado si la sesión es válida, o {@code null} si no hay sesión
     *         o esta es inválida.
     */
    public Usuario verificarSesionPersistente() {
        try {
            Path path = Paths.get(TOKEN_FILE);
            if (!Files.exists(path)) {
                return null;
            }

            String token = Files.readString(path).trim();
            if (token.isEmpty()) {
                Files.deleteIfExists(path);
                return null;
            }

            String tokenHash = hashSHA256(token);
            int idUsuario = sesionRepository.buscarPorTokenHash(tokenHash);

            if (idUsuario == -1) {
                Files.deleteIfExists(path);
                return null;
            }

            Usuario usuario = usuarioService.obtenerUsuarioPorId(idUsuario);
            if (usuario == null || Boolean.FALSE.equals(usuario.getEstado())) {
                Files.deleteIfExists(path);
                sesionRepository.eliminarPorUsuario(idUsuario);
                return null;
            }

            return usuario;
        } catch (Exception e) {
            System.err.println("Error al verificar sesión persistente: " + e.getMessage());
            return null;
        }
    }

    /**
     * Cierra la sesión persistente eliminando el token de la base de datos y el archivo local.
     */
    public void cerrarSesionPersistente() {
        try {
            Path path = Paths.get(TOKEN_FILE);
            if (Files.exists(path)) {
                String token = Files.readString(path).trim();
                if (!token.isEmpty()) {
                    String tokenHash = hashSHA256(token);
                    sesionRepository.eliminarToken(tokenHash);
                }
                Files.deleteIfExists(path);
                
            }
        } catch (Exception e) {
            System.err.println("Error al cerrar sesión persistente: " + e.getMessage());
        }
    }

    /**
     * Genera un hash SHA-256 de una cadena de texto.
     *
     * @param input Cadena a hashear.
     * @return Hash en formato hexadecimal.
     * @throws Exception si ocurre un error durante el cálculo del hash.
     */
    private String hashSHA256(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] hashBytes = md.digest(input.getBytes());
        return HexFormat.of().formatHex(hashBytes);
    }
}
