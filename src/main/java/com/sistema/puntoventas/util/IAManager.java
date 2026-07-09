package com.sistema.puntoventas.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class IAManager {

    private static final String IA_DIR = "ia";
    private static final String IA_SQL_DIR = "ia_sql";

    private static final String[][] RECURSOS_IA = {
            {"ia/prediccion_stock.py", "prediccion_stock.py"},
            {"ia/modelo_predictivo.py", "modelo_predictivo.py"},
            {"ia/modelo_prophet_personalizado.py", "modelo_prophet_personalizado.py"},
    };

    private static final String[][] RECURSOS_IA_SQL = {
            {"ia_sql/main.py", "main.py"},
            {"ia_sql/api_model_llm.py", "api_model_llm.py"},
            {"ia_sql/instrucciones.md", "instrucciones.md"},
            {"ia_sql/db_extructure.md", "db_extructure.md"},
            {"ia_sql/requirements.txt", "requirements.txt"},
    };

    private IAManager() {}

    public static String getIaDir() {
        return getBaseDir() + File.separator + IA_DIR;
    }

    public static String getIaSqlDir() {
        return getIaDir() + File.separator + IA_SQL_DIR;
    }

    public static String getModelosDir() {
        return getIaDir() + File.separator + "modelos_ia";
    }

    public static String getCsvDir() {
        return getIaDir();
    }

    private static String getBaseDir() {
        String appData = System.getenv("APPDATA");
        if (appData == null) {
            appData = System.getProperty("user.home") + File.separator + ".puntoVentas";
        }
        return appData + File.separator + "PuntoVentas";
    }

    public static void extraerScripts() {
        extraerGrupo(RECURSOS_IA, getIaDir());
        extraerGrupo(RECURSOS_IA_SQL, getIaSqlDir());
    }

    private static void extraerGrupo(String[][] recursos, String dirDestino) {
        File destDir = new File(dirDestino);
        destDir.mkdirs();

        for (String[] recurso : recursos) {
            String resourcePath = "/" + recurso[0];
            String fileName = recurso[1];
            File destFile = new File(destDir, fileName);

            try (InputStream in = IAManager.class.getResourceAsStream(resourcePath)) {
                if (in == null) {
                    System.err.println("IAManager: Recurso no encontrado en JAR: " + resourcePath);
                    continue;
                }
                try (OutputStream out = new FileOutputStream(destFile)) {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                    }
                }
            } catch (IOException e) {
                System.err.println("IAManager: Error extrayendo " + resourcePath + ": " + e.getMessage());
            }
        }
    }
}
