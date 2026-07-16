package com.sistema.puntoventas.controller.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.Categoria;
import com.sistema.puntoventas.service.EstadisticaService;
import com.sistema.puntoventas.service.ProductoService;
import com.sistema.puntoventas.repository.impl.EstadisticasRepositoryImpl;
import com.sistema.puntoventas.repository.impl.ProductoRepositoryImpl;
import com.sistema.puntoventas.util.MensajesAlerta;
import com.sistema.puntoventas.util.MetricasUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TableRow;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

import static com.sistema.puntoventas.util.MensajesAlerta.mostrarConfirmacion;
import static com.sistema.puntoventas.util.MensajesAlerta.mostrarMensaje;

/**
 * Controlador del panel de gestión de categorías.
 * Muestra la tabla de categorías con KPIs de métricas y permite agregar, editar y eliminar categorías.
 */
public class PanelPrincipalCategoriasController {

    @FXML
    private Label lblProductosActivos;
    @FXML
    private Label lblCategoriasActivas;
    @FXML
    private Label lblPlatillosActivos;
    @FXML
    private Label lblBajoStock;

    @FXML
    private Button btnAgregarProducto;
    @FXML
    private Button btnEditarProducto;
    @FXML
    private Button btnEliminarProducto;

    @FXML
    private TableView<Categoria> tableProductos;
    @FXML
    private TableColumn<Categoria, Integer> colId;
    @FXML
    private TableColumn<Categoria, String> colNombre;
    @FXML
    private TableColumn<Categoria, String> colDescripcion;
    @FXML
    private TableColumn<Categoria, String> colActiva;

    private ProductoService productoService;
    private EstadisticaService estadisticaService;

    /**
     * Configura las columnas de la tabla de categorías, carga los datos y métricas,
     * y asigna acciones a los botones CRUD.
     */
    public void initialize() {
        if (productoService == null) {
            productoService = new ProductoService();
        }
        if (estadisticaService == null) {
            estadisticaService = new EstadisticaService(new EstadisticasRepositoryImpl(), new ProductoRepositoryImpl());
        }

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombreCategoria"));
        colDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colActiva.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().isActiva() ? "Activa" : "Inactiva"));

        configurarRowFactory();
        cargarCategorias();
        actualizarMetricas();

        btnAgregarProducto.setOnAction(e -> abrirRegistroCategoria(null));
        btnEditarProducto.setOnAction(e -> editarCategoria());
        btnEliminarProducto.setOnAction(e -> eliminarCategoria());
    }

    private void configurarRowFactory() {
        tableProductos.setRowFactory(tv -> new TableRow<Categoria>() {
            @Override
            protected void updateItem(Categoria item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("row-inactivo");
                if (item == null || empty) {
                    return;
                }
                if (!item.isActiva()) {
                    getStyleClass().add("row-inactivo");
                }
            }
        });
    }

    private void cargarCategorias() {
        try {
            if (productoService == null) {
                productoService = new ProductoService();
            }

            List<Categoria> categorias = productoService.obtenerCategorias();
            tableProductos.getItems().setAll(categorias);
        } catch (Exception e) {
            MensajesAlerta.mostrarMensaje("ERROR", "Error al cargar categorias: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    /**
     * Abre el formulario de registro o edición de categoría en una ventana modal.
     * Si se pasa una categoría existente, carga el formulario en modo edición.
     */
    private void abrirRegistroCategoria(Categoria categoria) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sistema/puntoventas/PanelRegistrarCategoria.fxml"));
            Parent root = loader.load();

            PanelRegistrarCategoriaController controller = loader.getController();
            if (controller != null && categoria != null) {
                controller.cargarCategoria(categoria);
            }

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(categoria == null ? "Registrar categoria" : "Actualizar categoria");
            stage.setScene(new Scene(root, 640, 520));
            stage.showAndWait();

            cargarCategorias();
            actualizarMetricas();
        } catch (Exception e) {
            MensajesAlerta.mostrarMensaje("ERROR", "No se pudo abrir el formulario de categoria: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void editarCategoria() {
        Categoria seleccionada = tableProductos.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarMensaje("AVISO", "Seleccione una categoria para editar.", Alert.AlertType.WARNING);
            return;
        }
        abrirRegistroCategoria(seleccionada);
    }

    /**
     * Elimina la categoría seleccionada tras confirmación del usuario.
     */
    private void eliminarCategoria() {
        Categoria seleccionada = tableProductos.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarMensaje("AVISO", "Seleccione una categoria para eliminar.", Alert.AlertType.WARNING);
            return;
        }

        boolean confirmar = mostrarConfirmacion("Confirmacion", "Desea eliminar la categoria seleccionada?", Alert.AlertType.CONFIRMATION);
        if (!confirmar) {
            return;
        }

        try {
            if (productoService == null) {
                productoService = new ProductoService();
            }

            productoService.eliminarCategoria(seleccionada.getId());
            mostrarMensaje("EXITO", "Categoria eliminada correctamente.", Alert.AlertType.INFORMATION);
            cargarCategorias();
            actualizarMetricas();
        } catch (Exception e) {
            mostrarMensaje("ERROR", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private void actualizarMetricas() {
        try {
            MetricasUtil.actualizarCards(estadisticaService, lblProductosActivos,
                    lblCategoriasActivas, lblPlatillosActivos, lblBajoStock);
        } catch (Exception e) {
            System.err.println("Error al actualizar metricas: " + e.getMessage());
        }
    }
}
