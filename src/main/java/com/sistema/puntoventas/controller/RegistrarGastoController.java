package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.modelo.Gasto;
import com.sistema.puntoventas.service.GastoService;
import com.sistema.puntoventas.util.AlertaCamposVacios;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class RegistrarGastoController implements Initializable {

    @FXML private TextField txtNombre;
    @FXML private TextField txtMonto;
    @FXML private TextArea txtDescripcion;
    @FXML private Label lblEstado;
    @FXML private Button btnGuardar;

    private GastoService gastoService;
    private Runnable onGastoRegistrado;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        AlertaCamposVacios.resaltarSiVacio(txtNombre, txtMonto);
        AlertaCamposVacios.configurarValidacionAutomatica(txtNombre, txtMonto);
        gastoService = new GastoService();
        lblEstado.setText("Complete los campos del gasto");

        txtMonto.setTextFormatter(new TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.matches("\\d*\\.?\\d{0,2}") && newText.length() <= 12) {
                return change;
            }
            return null;
        }));
    }

    public void setOnGastoRegistrado(Runnable callback) {
        this.onGastoRegistrado = callback;
    }

    @FXML
    void guardarGasto(ActionEvent event) {
        String nombre = txtNombre.getText().trim();
        String montoStr = txtMonto.getText().trim();
        String descripcion = txtDescripcion.getText().trim();

        if (nombre.isEmpty() || montoStr.isEmpty()) {
            mostrarAlerta("Campos requeridos", "Nombre y Monto son obligatorios.", Alert.AlertType.WARNING);
            return;
        }

        double monto;
        try {
            monto = Double.parseDouble(montoStr);
            if (monto <= 0) {
                mostrarAlerta("Monto inválido", "El monto debe ser mayor a cero.", Alert.AlertType.WARNING);
                return;
            }
        } catch (NumberFormatException e) {
            mostrarAlerta("Monto inválido", "Ingrese un valor numérico válido.", Alert.AlertType.WARNING);
            return;
        }

        Gasto gasto = new Gasto();
        gasto.setNombre(nombre);
        gasto.setMonto(monto);
        gasto.setFecha(LocalDate.now().toString());
        gasto.setIdUsuario(LoginController.usuarioLogueado != null ? LoginController.usuarioLogueado.getId() : 0);
        gasto.setDescripcion(descripcion);

        try {
            gastoService.registrarGasto(gasto);
            mostrarAlerta("Éxito", "Gasto registrado correctamente.", Alert.AlertType.INFORMATION);
            limpiarCampos();
            if (onGastoRegistrado != null) {
                onGastoRegistrado.run();
            }
            cerrarVentana();
        } catch (Exception e) {
            mostrarAlerta("Error", "No se pudo registrar el gasto: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void limpiarCampos() {
        txtNombre.clear();
        txtMonto.clear();
        txtDescripcion.clear();
        lblEstado.setText("Gasto registrado correctamente");
    }

    private void cerrarVentana() {
        Stage stage = (Stage) btnGuardar.getScene().getWindow();
        stage.close();
    }

    private void mostrarAlerta(String titulo, String contenido, Alert.AlertType tipo) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(contenido);
        alerta.showAndWait();
    }
}
