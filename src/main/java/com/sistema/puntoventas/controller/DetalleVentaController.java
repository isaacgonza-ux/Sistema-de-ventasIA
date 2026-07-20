package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.modelo.ventaAplicacion;
import com.sistema.puntoventas.modelo.moduloProducto.Platillo;
import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.util.FormatUtil;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controlador del modal de detalle de venta.
 * Muestra la información completa de una venta (fecha, tipo de pago, total)
 * y una tabla con el desglose de productos y platillos vendidos con sus precios.
 */
public class DetalleVentaController {

    @FXML
    private Label lblFecha;

    @FXML
    private Label lblTipoPago;

    @FXML
    private TableView<DetalleItem> tablaDetalle;

    @FXML
    private TableColumn<DetalleItem, String> colNombre;

    @FXML
    private TableColumn<DetalleItem, String> colTipo;

    @FXML
    private TableColumn<DetalleItem, Integer> colCantidad;

    @FXML
    private TableColumn<DetalleItem, Double> colPrecio;

    @FXML
    private Label lblTotal;

    @FXML
    private Button btnCerrar;

    /**
     * Configura las columnas de la tabla de detalle (nombre, tipo, precio)
     * y el botón de cerrar.
     */
    public void initialize() {
        colNombre.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().nombre));
        colTipo.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().tipo));
        colCantidad.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().cantidad).asObject());
        colPrecio.setCellValueFactory(cellData -> new SimpleDoubleProperty(cellData.getValue().subtotal).asObject());
        colPrecio.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText((empty || value == null) ? null : "$ " + FormatUtil.formatoMoneda(value));
            }
        });

        if (btnCerrar != null) {
            btnCerrar.setOnAction(e -> cerrarVentana());
        }
    }

    /**
     * Carga los datos de la venta en el modal: labels de fecha, tipo de pago y total,
     * y la tabla de detalle con productos y platillos.
     */
    public void cargarDetalle(ventaAplicacion ventaApp) {
        if (ventaApp == null) return;

        lblFecha.setText("Fecha: " + ventaApp.getVenta().getFechaHora());
        lblTipoPago.setText("Tipo Pago: " + ventaApp.getVenta().getTipoPago());
        lblTotal.setText("Total: $ " + FormatUtil.formatoMoneda(ventaApp.getVenta().getTotalVenta()));

        ObservableList<DetalleItem> items = FXCollections.observableArrayList();

        if (ventaApp.getDetalleVentas() != null) {
            Map<String, DetalleItem> agrupados = new LinkedHashMap<>();
            for (Producto p : ventaApp.getDetalleVentas()) {
                agrupados.merge(p.getNombre(),
                    new DetalleItem(p.getNombre(), "Producto", p.getPrecioVenta(), 1),
                    (existente, nuevo) -> new DetalleItem(existente.nombre, existente.tipo,
                        existente.precioUnitario, existente.cantidad + 1));
            }
            items.addAll(agrupados.values());
        }

        if (ventaApp.getDetallePlatillos() != null) {
            Map<String, DetalleItem> agrupados = new LinkedHashMap<>();
            for (Platillo pl : ventaApp.getDetallePlatillos()) {
                agrupados.merge(pl.getNombre(),
                    new DetalleItem(pl.getNombre(), "Platillo", pl.getPrecio(), 1),
                    (existente, nuevo) -> new DetalleItem(existente.nombre, existente.tipo,
                        existente.precioUnitario, existente.cantidad + 1));
            }
            items.addAll(agrupados.values());
        }

        tablaDetalle.setItems(items);
    }

    private void cerrarVentana() {
        Stage stage = (Stage) btnCerrar.getScene().getWindow();
        stage.close();
    }

    public static class DetalleItem {
        final String nombre;
        final String tipo;
        final double precioUnitario;
        final int cantidad;
        final double subtotal;

        DetalleItem(String nombre, String tipo, double precioUnitario, int cantidad) {
            this.nombre = nombre;
            this.tipo = tipo;
            this.precioUnitario = precioUnitario;
            this.cantidad = cantidad;
            this.subtotal = precioUnitario * cantidad;
        }
    }
}
