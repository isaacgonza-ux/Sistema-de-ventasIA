package com.sistema.puntoventas.conexion;

import java.io.File;

public class DatabaseConfig {
    private static final String DB_NAME = "DBventasInventario.db";

    private static String getDbDir() {
        String appData = System.getenv("APPDATA");
        if (appData == null) {
            appData = System.getProperty("user.home") + File.separator + ".puntoVentas";
        }
        String dir = appData + File.separator + "PuntoVentas";
        new File(dir).mkdirs();
        return dir;
    }

    public static String getUrl() {
        return "jdbc:sqlite:" + getDbDir() + File.separator + DB_NAME + "?foreign_keys=on";
    }

    public static File getDbFile() {
        return new File(getDbDir(), DB_NAME);
    }
}
