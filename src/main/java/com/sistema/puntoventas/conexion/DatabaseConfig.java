package com.sistema.puntoventas.conexion;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Provee la configuración de conexión a la base de datos SQLite del sistema PuntoVentas.
 * <p>
 * Centraliza las rutas del archivo de base de datos y la construcción de la URL JDBC,
 * asegurando que el directorio de datos exista antes de establecer la conexión.
 * Incluye la activación de claves foráneas via {@code ?foreign_keys=on}.
 */
public class DatabaseConfig {
    private static final String DB_NAME = "DBventasInventario.db";
    private static HikariDataSource dataSource;

    static {
        iniciarPool();
    }

    /**
     * Inicializa el pool de conexiones HikariCP a la base de datos SQLite.
     * <p>
     * Si ya existe un pool activo, lo cierra primero para evitar fugas de recursos.
     * Se utiliza para restaurar las conexiones después de operaciones que requieren
     * cerrar el pool (como restaurar un respaldo de la base de datos).
     */
    public static synchronized void iniciarPool() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }

        try {
            HikariConfig hikariConfig = new HikariConfig();
            hikariConfig.setJdbcUrl(getUrl());
            hikariConfig.setDriverClassName("org.sqlite.JDBC");
            hikariConfig.setMaximumPoolSize(5);
            hikariConfig.setMinimumIdle(2);
            hikariConfig.setIdleTimeout(30000);
            hikariConfig.setConnectionTimeout(10000);

            dataSource = new HikariDataSource(hikariConfig);

        } catch (Exception e) {
            System.err.println("Error fatal al inicializar el Pool de Conexiones: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private static String getDbDir() {
        String appData = System.getenv("APPDATA");
        if (appData == null) {
            appData = System.getProperty("user.home") + File.separator + ".puntoVentas";
        }
        String dir = appData + File.separator + "PuntoVentas";
        new File(dir).mkdirs();
        return dir;
    }

    /**
     * Construye y retorna la URL JDBC completa para conectarse a la base de datos SQLite.
     * <p>
     * La URL incluye la ruta absoluta del archivo de BD dentro de {@code %APPDATA%/PuntoVentas/}
     * y el parámetro {@code foreign_keys=on}.
     *
     * @return URL JDBC en formato {@code jdbc:sqlite:<ruta>?foreign_keys=on}.
     */
    public static String getUrl() {
        return "jdbc:sqlite:" + getDbDir() + File.separator + DB_NAME + "?foreign_keys=on";
    }


    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public static void cerrarPool(){
        if(dataSource != null && !dataSource.isClosed()){
            dataSource.close();
            System.out.println("Pool de conexiones cerrado correctamente.");
        }
    }

    /**
     * Retorna el objeto {@code File} que representa el archivo de base de datos SQLite.
     *
     * @return Archivo de base de datos en {@code %APPDATA%/PuntoVentas/DBventasInventario.db}.
     */
    public static File getDbFile() {
        return new File(getDbDir(), DB_NAME);
    }
}
