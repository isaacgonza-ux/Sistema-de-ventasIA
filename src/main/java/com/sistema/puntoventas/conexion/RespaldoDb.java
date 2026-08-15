package com.sistema.puntoventas.conexion;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;

/**
 * Gestiona las operaciones de respaldo y restauración de la base de datos SQLite.
 * <p>
 * Utiliza {@code VACUUM INTO} para crear copias de seguridad consistentes sin bloquear
 * la base de datos activa. Implementa rotación automática de respaldos (conserva los 10
 * más recientes) y un mecanismo de restauración con "paracaídas" (copia temporal {@code .bak})
 * para evitar pérdida de datos ante fallos.
 */
public class RespaldoDb {

    private static final int MAX_RESPALDOS = 10;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm");

    /**
     * Retorna el directorio donde se almacenan los archivos de respaldo.
     * <p>
     * La ruta es {@code %APPDATA%/PuntoVentas/respaldos/}. Crea el directorio si no existe.
     *
     * @return Directorio de respaldos.
     */
    public static File getDirectorioRespaldos() {
        File dir = new File(System.getenv("APPDATA") + File.separator + "PuntoVentas" + File.separator + "respaldos");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    /**
     * Ejecuta un respaldo completo de la base de datos usando {@code VACUUM INTO}.
     * <p>
     * Verifica que el archivo de BD exista, genera un nombre con marca de tiempo
     * ({@code respaldo_bd_yyyy-MM-dd_HH-mm.db}) y ejecuta {@code VACUUM INTO} para crear
     * una copia consistente incluso con la BD en uso.
     *
     * @param carpetaDestino Directorio donde se almacenará el respaldo.
     * @return Archivo del respaldo creado, o {@code null} si falla o la BD no existe.
     */
    public static File realizarRespaldo(File carpetaDestino) {
        File archivoOriginal = DatabaseConfig.getDbFile();
        if (!archivoOriginal.exists()) {
            System.err.println("La base de datos no existe: " + archivoOriginal.getAbsolutePath());
            return null;
        }

        String fecha = LocalDateTime.now().format(FORMATO_FECHA);
        String nombreRespaldo = "respaldo_bd_" + fecha + ".db";
        File archivoCopia = new File(carpetaDestino, nombreRespaldo);

        try {
            if (!carpetaDestino.exists()) {
                carpetaDestino.mkdirs();
            }

            try (Connection conn = DriverManager.getConnection(DatabaseConfig.getUrl());
                 Statement stmt = conn.createStatement()) {
                stmt.execute("VACUUM INTO '" + archivoCopia.getAbsolutePath().replace("'", "''") + "'");
            }

            System.out.println("Respaldo realizado exitosamente: " + archivoCopia.getAbsolutePath());
            return archivoCopia;

        } catch (SQLException e) {
            System.err.println("Error al realizar el respaldo: " + e.getMessage());
            return null;
        }
    }

    /**
     * Elimina los respaldos más antiguos cuando se supera el límite máximo.
     * <p>
     * Filtra archivos que coinciden con el patrón {@code respaldo_bd_*.db}, los ordena
     * por fecha de modificación y elimina los más viejos hasta respetar el límite.
     *
     * @param carpeta      Directorio donde se encuentran los respaldos.
     * @param maxRespaldos Número máximo de respaldos a conservar.
     */
    public static void limpiarRespaldosAntiguos(File carpeta, int maxRespaldos) {
        File[] archivos = carpeta.listFiles((dir, name) -> name.startsWith("respaldo_bd_") && name.endsWith(".db"));
        if (archivos == null || archivos.length <= maxRespaldos) {
            return;
        }

        Arrays.sort(archivos, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));

        int aEliminar = archivos.length - maxRespaldos;
        for (int i = 0; i < aEliminar; i++) {
            if (archivos[i].delete()) {
                System.out.println("Respaldo antiguo eliminado: " + archivos[i].getName());
            }
        }
    }

    /**
     * Espera a que el archivo deje de estar bloqueado por otro proceso.
     * <p>
     * Reintenta con backoff lineal (100ms, 200ms, 300ms...) hasta maxIntentos.
     * Usa {@code Files.move(archivo, archivo)} como test: es un no-op exitoso si el archivo
     * no está bloqueado, y lanza excepción si el SO aún mantiene un lock.
     *
     * @param archivo    Archivo a verificar.
     * @param maxIntentos Número máximo de intentos.
     * @return {@code true} si el archivo está libre, {@code false} si sigue bloqueado.
     */
    private static boolean esperarArchivoLibre(File archivo, int maxIntentos) {
        for (int i = 0; i < maxIntentos; i++) {
            try {
                java.nio.file.Files.move(archivo.toPath(), archivo.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                return true;
            } catch (Exception e) {
                try {
                    Thread.sleep(100L * (i + 1));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return false;
    }

    /**
     * Restaura una copia de seguridad en segundo plano reemplazando la base de datos activa.
     * <p>
     * Implementa un mecanismo seguro de tres fases: (1) cierra el pool de conexiones para
     * liberar el lock del archivo en Windows, (2) renombra la BD activa a {@code .bak}
     * como paracaídas, (3) copia el respaldo como nueva BD activa. Si la copia falla, restaura
     * automáticamente el archivo {@code .bak} para evitar pérdida total de datos.
     * Re-inicializa el pool de conexiones al finalizar (éxito o fallo).
     *
     * @param nombreArchivoRespaldo Nombre del archivo de respaldo (ej: {@code respaldo_bd_2026-07-13_10-30.db}).
     * @return {@code CompletableFuture} que retorna {@code true} si la restauración fue exitosa.
     */
    public static CompletableFuture<Boolean> restaurarRespaldo(String nombreArchivoRespaldo){
        return CompletableFuture.supplyAsync(() ->{
            System.out.println("Iniciando restauración de la base de datos en segundo plano...");

            File carpetaDestino = getDirectorioRespaldos();
            File archivoRespaldo = new File(carpetaDestino, nombreArchivoRespaldo);
            File bdActiva = DatabaseConfig.getDbFile();

            if(!archivoRespaldo.exists()){
                System.out.println("No existe base de datos de respaldo en la ruta: " + archivoRespaldo.getAbsolutePath());
                return false;
            }

            if(!archivoRespaldo.getName().startsWith("respaldo_bd_") || !archivoRespaldo.getName().endsWith(".db")){
                System.out.println("Error: Archivo de respaldo no válido: " + archivoRespaldo.getName());
                return false;
            }

            File bdTemporalBak = new File(bdActiva.getParent(), bdActiva.getName() + ".bak");

            // Hacer checkpoint de WAL para fusionar transacciones pendientes y liberar locks nativos
            try (Connection conn = DatabaseConfig.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA wal_checkpoint(TRUNCATE)");
                System.out.println("[Restaurador] WAL checkpoint completado.");
            } catch (SQLException e) {
                System.err.println("Error al hacer WAL checkpoint: " + e.getMessage());
            }

            // Cerrar pool para liberar el lock del archivo en Windows
            DatabaseConfig.cerrarPool();

            // Forzar GC para liberar handles nativos del driver SQLite JDBC
            System.gc();
            try {
                Thread.sleep(500);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                DatabaseConfig.iniciarPool();
                return false;
            }

            // Esperar a que el SO libere los handles del archivo (backoff: 100ms, 200ms, 300ms...)
            if (!esperarArchivoLibre(bdActiva, 10)) {
                System.err.println("No se pudo liberar el archivo de BD después de cerrar el pool.");
                DatabaseConfig.iniciarPool();
                return false;
            }

            try {
                if (bdActiva.exists()) {
                    java.nio.file.Files.move(bdActiva.toPath(), bdTemporalBak.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    System.out.println("[Restaurador] Base de datos activa resguardada en archivo temporal.");
                }

                try {

                    java.nio.file.Files.copy(archivoRespaldo.toPath(), bdActiva.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

                    if (bdTemporalBak.exists()) {
                        bdTemporalBak.delete();
                    }

                    System.out.println("Restauración física completada con éxito desde: " + archivoRespaldo.getName());

                    // Re-inicializar pool con la nueva BD
                    DatabaseConfig.iniciarPool();

                    return true;

                } catch (Exception e) {
                    System.err.println("Error durante la copia del respaldo. Activando plan de evacuación...");
                    if (bdTemporalBak.exists()) {
                        esperarArchivoLibre(bdTemporalBak, 5);
                        java.nio.file.Files.move(bdTemporalBak.toPath(), bdActiva.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        System.out.println("[Restaurador] Sistema revertido a su estado original para evitar pérdida total.");
                    }

                    // Re-inicializar pool incluso en rollback
                    DatabaseConfig.iniciarPool();

                    throw e;
                }

            } catch (Exception e) {
                System.err.println("Error crítico en la restauración: " + e.getMessage());
                // Asegurar que el pool se re-inicialice aunque falle todo
                DatabaseConfig.iniciarPool();
                return false;
            }
        });

    }
}
