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

    public static CompletableFuture<Boolean> respaldoSegundoPlano() {
        return CompletableFuture.supplyAsync(() -> {
            System.out.println("Iniciando respaldo de la base de datos en segundo plano...");
            File carpetaDestino = getDirectorioRespaldos();
            File respaldo = realizarRespaldo(carpetaDestino);

            if (respaldo != null) {
                limpiarRespaldosAntiguos(carpetaDestino, MAX_RESPALDOS);
                System.out.println("Respaldo de la base de datos completado exitosamente.");
                return true;
            } else {
                System.err.println("Fallo el respaldo de la base de datos.");
                return false;
            }
        });
    }
}
