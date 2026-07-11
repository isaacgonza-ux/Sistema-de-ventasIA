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

public class RespaldoDb {

    private static final int MAX_RESPALDOS = 10;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm");

    public static File getDirectorioRespaldos() {
        File dir = new File(System.getenv("APPDATA") + File.separator + "PuntoVentas" + File.separator + "respaldos");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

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




    public static CompletableFuture<Boolean> restaurarRespaldo(String nombreArchivoRespaldo){
        return CompletableFuture.supplyAsync(() ->{
            System.out.println("Iniciando restauración de la base de datos en segundo plano...");

            File carpetaDestino = getDirectorioRespaldos();
            File archivoRespaldo = new File(carpetaDestino, nombreArchivoRespaldo);
            File bdActiva = DatabaseConfig.getDbFile();

            if(!archivoRespaldo.exists()){
                System.out.println("No existe base de datos de respaldo en la ruta" + archivoRespaldo.getAbsolutePath());
                return false;
            }

            if(!archivoRespaldo.getName().startsWith("respaldo_db") || !archivoRespaldo.getName().endsWith(".db")){
                System.out.println("Error: Archivo de respaldo no válido" + archivoRespaldo.getName());
                return false;
            }

            // Creamos la abstracción para nuestro archivo de seguridad temporal (.bak)
            File bdTemporalBak = new File(bdActiva.getParent(), bdActiva.getName() + ".bak");

            try {
                // Renombrar la base de datos actual en lugar de borrarla de inmediato.
                // Esto nos protege si el archivo de respaldo seleccionado está corrupto por dentro.
                if (bdActiva.exists()) {
                    java.nio.file.Files.move(bdActiva.toPath(), bdTemporalBak.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    System.out.println("[Restaurador] Base de datos activa resguardada en archivo temporal.");
                }

                try {

                    java.nio.file.Files.copy(archivoRespaldo.toPath(), bdActiva.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

                    // Si la copia  se realiza con éxito, eliminamos el paracaídas de forma segura
                    if (bdTemporalBak.exists()) {
                        bdTemporalBak.delete();
                    }

                    System.out.println("Restauración física completada con éxito desde: " + archivoRespaldo.getName());
                    return true;

                } catch (Exception e) {
                    System.err.println("Error durante la copia del respaldo. Activando plan de evacuación...");
                    // Si algo falló al copiar el respaldo, restauramos la versión original activa
                    if (bdTemporalBak.exists()) {
                        java.nio.file.Files.move(bdTemporalBak.toPath(), bdActiva.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        System.out.println("[Restaurador] Sistema revertido a su estado original para evitar pérdida total.");
                    }
                    throw e; // Relanzar para procesar en el bloque catch externo
                }

            } catch (Exception e) {
                System.err.println(" Falló crítico en la restauración: " + e.getMessage());
                return false;
            }
        });

    }
}
