package com.sistema.puntoventas.controller.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.Platillo;
import com.sistema.puntoventas.service.PlatilloService;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Controlador del modal de fabricación de platillos.
 * Muestra los datos del platillo seleccionado (nombre, fabricados actuales, fabricables disponibles),
 * permite ingresar la cantidad a fabricar y descuenta los ingredientes del inventario.
 */
public class PanelFabricarPlatilloController {

    @FXML
    private Label lblNombrePlatillo;

    @FXML
    private Label lblFabricadosActuales;

    @FXML
    private Label lblFabricablesDisponibles;

    @FXML
    private TextField txtCantidadFabricar;

    @FXML
    private Label lblEstado;

    @FXML
    private Button btnCancelar;

    @FXML
    private Button btnConfirmarFabricar;

    private PlatilloService platilloService;
    private Platillo platilloSeleccionado;

    /**
     * Inicializa el servicio y configura las acciones de los botones confirmar y cancelar.
     */
    public void initialize() {
        platilloService = new PlatilloService();

        if (btnCancelar != null) {
            btnCancelar.setOnAction(e -> cerrarVentana());
        }

        if (btnConfirmarFabricar != null) {
            btnConfirmarFabricar.setOnAction(e -> confirmarFabricacion());
        }
    }

    /**
     * Carga los datos del platillo seleccionado en el modal.
     * Muestra el nombre, los fabricados actuales y los fabricables disponibles.
     */
    public void cargarDatosFabricacion(Platillo platillo) {
        this.platilloSeleccionado = platillo;
        if (platillo == null) return;

        lblNombrePlatillo.setText("Platillo: " + platillo.getNombre());
        lblFabricadosActuales.setText("Fabricados actuales: " + platillo.getFabricados());

        try {
            int fabricables = platilloService.calcularStockDisponibleTiempoReal(platillo);
            lblFabricablesDisponibles.setText("Fabricables con stock actual: " + fabricables);
        } catch (Exception e) {
            lblFabricablesDisponibles.setText("Fabricables con stock actual: No calculable");
            System.err.println("No se pudieron calcular fabricables: " + e.getMessage());
        }
    }

    /**
     * Valida la cantidad ingresada, descuenta ingredientes del inventario,
     * incrementa el contador de fabricados y actualiza los labels del modal.
     */
    private void confirmarFabricacion() {
        if (platilloSeleccionado == null) return;

        String cantidadStr = txtCantidadFabricar.getText().trim();
        if (cantidadStr.isEmpty()) {
            lblEstado.setText("Ingrese una cantidad válida.");
            return;
        }

        try {
            int cantidad = Integer.parseInt(cantidadStr);
            platilloService.fabricarPlatillo(platilloSeleccionado, cantidad);

            lblEstado.setText("Se fabricaron " + cantidad + " unidades de " + platilloSeleccionado.getNombre());
            lblFabricadosActuales.setText("Fabricados actuales: " + platilloSeleccionado.getFabricados());

            try {
                int fabricables = platilloService.calcularStockDisponibleTiempoReal(platilloSeleccionado);
                lblFabricablesDisponibles.setText("Fabricables con stock actual: " + fabricables);
            } catch (Exception e) {
                lblFabricablesDisponibles.setText("Fabricables con stock actual: No calculable");
            }

            txtCantidadFabricar.clear();
        } catch (NumberFormatException e) {
            lblEstado.setText("Ingrese un número entero válido.");
        } catch (Exception e) {
            lblEstado.setText("Error: " + e.getMessage());
        }
    }

    private void cerrarVentana() {
        if (btnCancelar != null) {
            Stage stage = (Stage) btnCancelar.getScene().getWindow();
            stage.close();
        }
    }
}
