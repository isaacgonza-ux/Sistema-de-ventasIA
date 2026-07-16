package com.sistema.puntoventas.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;

import java.util.Optional;

public class MensajesAlerta {

    private static final String CSS_PATH =
            MensajesAlerta.class.getResource("/com/sistema/puntoventas/css/alertas.css").toExternalForm();

    public static void mostrarMensaje(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert alert = new Alert(tipo);
        aplicarEstilo(alert);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    public static boolean mostrarConfirmacion(String titulo, String mensaje, Alert.AlertType tipo) {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        aplicarEstilo(confirmacion);
        confirmacion.setTitle(titulo);
        confirmacion.setHeaderText(null);
        confirmacion.setContentText(mensaje);
        Optional<ButtonType> resultado = confirmacion.showAndWait();

        return resultado.isPresent() && resultado.get() == ButtonType.OK;
    }

    private static void aplicarEstilo(Alert alert) {
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.getStylesheets().add(CSS_PATH);
        dialogPane.getStyleClass().add("alert-custom");
    }
}
