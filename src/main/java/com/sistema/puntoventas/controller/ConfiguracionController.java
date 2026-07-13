package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.conexion.RespaldoDb;
import com.sistema.puntoventas.util.MensajesAlerta;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Controlador del panel de configuración del sistema.
 * Permite crear respaldos de la base de datos y restaurar respaldos anteriores,
 * ambos ejecutados de forma asíncrona para no bloquear la interfaz.
 */
public class ConfiguracionController {

    @FXML private Button btnCrearRespaldo;
    @FXML private Button btnRestaurarRespaldo;

    /**
     * Asigna las acciones de crear y restaurar respaldo a los botones correspondientes.
     */
    @FXML
    public void initialize() {
        btnCrearRespaldo.setOnAction(this::crearRespaldo);
        btnRestaurarRespaldo.setOnAction(this::restaurarRespaldo);
        btnRestaurarRespaldo.setDisable(false);
    }

    /**
     * Crea un respaldo de la base de datos de forma asíncrona tras confirmación del usuario.
     * Deshabilita el botón durante la operación y limpia respaldos antiguos al completar.
     */
    private void crearRespaldo(ActionEvent event) {
        boolean confirmar = MensajesAlerta.mostrarConfirmacion(
                "Crear Respaldo",
                "¿Desea crear un respaldo de la base de datos?",
                Alert.AlertType.CONFIRMATION
        );

        if (!confirmar) {
            return;
        }

        btnCrearRespaldo.setDisable(true);
        btnCrearRespaldo.setText("Creando respaldo...");

        CompletableFuture<Boolean> resultado = CompletableFuture.supplyAsync(() -> {
            File carpetaDestino = RespaldoDb.getDirectorioRespaldos();
            File respaldo = RespaldoDb.realizarRespaldo(carpetaDestino);
            if (respaldo != null) {
                RespaldoDb.limpiarRespaldosAntiguos(carpetaDestino, 10);
                return true;
            }
            return false;
        });

        resultado.thenAccept(exito -> Platform.runLater(() -> {
            btnCrearRespaldo.setDisable(false);
            btnCrearRespaldo.setText("Crear Respaldo");

            if (exito) {
                MensajesAlerta.mostrarMensaje("Respaldo",
                        "Respaldo creado exitosamente en:\n" + RespaldoDb.getDirectorioRespaldos(),
                        Alert.AlertType.INFORMATION);
            } else {
                MensajesAlerta.mostrarMensaje("Respaldo", "Error al crear el respaldo.", Alert.AlertType.ERROR);
            }
        }));
    }

    /**
     * Restaura un respaldo seleccionado de forma asíncrona tras crear un respaldo de seguridad.
     * Muestra un diálogo de selección con los respaldos disponibles ordenados por fecha.
     */
    private void restaurarRespaldo(ActionEvent event) {
        boolean confirmar = MensajesAlerta.mostrarConfirmacion(
                "Restaurar Base de Datos",
                "Se creará un respaldo de seguridad antes de restaurar. ¿Continuar?",
                Alert.AlertType.WARNING
        );
        if (!confirmar) return;

        File carpeta = RespaldoDb.getDirectorioRespaldos();
        File[] archivos = carpeta.listFiles((dir, name) ->
                name.startsWith("respaldo_bd_") && name.endsWith(".db"));

        if (archivos == null || archivos.length == 0) {
            MensajesAlerta.mostrarMensaje("Restaurar", "No hay respaldos disponibles.", Alert.AlertType.WARNING);
            return;
        }

        Arrays.sort(archivos, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        List<String> nombresArchivos = Arrays.stream(archivos)
                .map(File::getName)
                .collect(Collectors.toList());

        ChoiceDialog<String> dialog = new ChoiceDialog<>(nombresArchivos.get(0), nombresArchivos);
        dialog.setTitle("Seleccionar Respaldo");
        dialog.setHeaderText("Elija el respaldo a restaurar:");
        dialog.setContentText("Respaldo:");
        Optional<String> resultado = dialog.showAndWait();

        if (!resultado.isPresent()) return;

        btnRestaurarRespaldo.setDisable(true);
        btnRestaurarRespaldo.setText("Restaurando...");

        CompletableFuture<Boolean> restore = RespaldoDb.restaurarRespaldo(resultado.get());
        restore.thenAccept(exito -> Platform.runLater(() -> {
            btnRestaurarRespaldo.setDisable(false);
            btnRestaurarRespaldo.setText("Restaurar");

            if (exito) {
                MensajesAlerta.mostrarMensaje("Restaurar",
                        "Base de datos restaurada exitosamente.\nSe recomienda reiniciar la aplicación.",
                        Alert.AlertType.INFORMATION);
            } else {
                MensajesAlerta.mostrarMensaje("Restaurar",
                        "Error al restaurar la base de datos.", Alert.AlertType.ERROR);
            }
        }));
    }
}
