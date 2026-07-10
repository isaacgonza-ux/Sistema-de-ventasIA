package com.sistema.puntoventas.conexion;

import java.io.File;

public class DatabaseConfig {
    private static final String DB_NAME = "DBventasInventario.db";

    public static String getUrl() {
        String appData = System.getenv("APPDATA");
        if (appData == null) {
            appData = System.getProperty("user.home") + File.separator + ".puntoVentas";
        }
        String dir = appData + File.separator + "PuntoVentas";
        new File(dir).mkdirs();
        return "jdbc:sqlite:" + dir + File.separator + DB_NAME + "?foreign_keys=on";
    }
}
