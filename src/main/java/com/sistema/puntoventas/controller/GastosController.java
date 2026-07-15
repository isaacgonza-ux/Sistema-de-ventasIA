package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.modelo.Gasto;
import com.sistema.puntoventas.service.GastoService;
import com.sistema.puntoventas.util.FormatUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class GastosController implements Initializable {

    @FXML private TableView<Gasto> tablaGastos;
    @FXML private TableColumn<Gasto, Integer> colId;
    @FXML private TableColumn<Gasto, String> colNombre;
    @FXML private TableColumn<Gasto, Double> colMonto;
    @FXML private TableColumn<Gasto, String> colFecha;
    @FXML private TableColumn<Gasto, String> colDescripcion;
    @FXML private Label lblTotalGastos;
    @FXML private Button btnNuevoGasto;

    private GastoService gastoService;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        gastoService = new GastoService();

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colMonto.setCellValueFactory(new PropertyValueFactory<>("monto"));
        colFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));

        colMonto.setCellFactory(col -> new TableCell<Gasto, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(FormatUtil.formatoMoneda(item));
            }
        });

        btnNuevoGasto.setOnAction(e -> abrirModalNuevoGasto());
        cargarGastos();
    }

    private void cargarGastos() {
        List<Gasto> lista = gastoService.obtenerTodosGastos();
        ObservableList<Gasto> datos = FXCollections.observableArrayList(lista);
        tablaGastos.setItems(datos);

        double total = lista.stream().mapToDouble(Gasto::getMonto).sum();
        lblTotalGastos.setText("$ " + FormatUtil.formatoMoneda(total));
    }

    private void abrirModalNuevoGasto() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sistema/puntoventas/RegistrarGasto.fxml"));
            Parent root = loader.load();

            RegistrarGastoController controlador = loader.getController();
            controlador.setOnGastoRegistrado(this::cargarGastos);

            Stage stage = new Stage();
            stage.setTitle("Registrar Nuevo Gasto");
            stage.setScene(new Scene(root, 500, 400));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.showAndWait();
        } catch (Exception e) {
            mostrarAlerta("Error", "No se pudo abrir el formulario: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void mostrarAlerta(String titulo, String contenido, Alert.AlertType tipo) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(contenido);
        alerta.showAndWait();
    }
}
