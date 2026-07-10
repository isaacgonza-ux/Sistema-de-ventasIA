package com.sistema.puntoventas.util;

import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ExportadorCSV {
    public static boolean exportarResultadosIA(List<Map<String, String>> datos, Stage stageActual) {
        if(datos == null || datos.isEmpty()) {
            System.out.println("No hay datos para exportar.");
            return false;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar resultados de IA como CSV");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo CSV (*.csv)", "*.csv"));
        fileChooser.setInitialFileName("reporte_negocio.csv");


        File archivoDestino = fileChooser.showSaveDialog(stageActual);

        if(archivoDestino != null) {
            try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(archivoDestino), StandardCharsets.UTF_8))) {
                writer.write("\uFEFF"); // BOM para UTF-8
                Set<String> columnas = datos.get(0).keySet();

                String cabecera = String.join(";", columnas);
                writer.write(cabecera);
                writer.newLine();

                //Recorremos cada fila de datos que trajo la IA
                for (Map<String, String> fila : datos) {
                    StringBuilder lineaFila = new StringBuilder();

                    for (String columna : columnas) {
                        Object valor = fila.get(columna);


                        String textoValor = (valor != null) ? valor.toString() : "";

                        // Si el texto contiene punto y coma, lo limpiamos para no romper las columnas
                        textoValor = textoValor.replace(";", ",");

                        lineaFila.append(textoValor).append(";");
                    }

                    // Quitar el último punto y coma sobrante de la línea
                    if (lineaFila.length() > 0) {
                        lineaFila.setLength(lineaFila.length() - 1);
                    }

                    // Escribir la fila en el archivo
                    writer.write(lineaFila.toString());
                    writer.newLine();
                }

                System.out.println("¡Reporte exportado con éxito en: " + archivoDestino.getAbsolutePath());
                return true;

            } catch (IOException e) {
                System.err.println("Error al generar el archivo CSV: " + e.getMessage());
                return false;
            }
        }

        System.out.println("El usuario canceló la exportación del archivo CSV.");
        return false;
    }
}
