package com.sistema.puntoventas.controller.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.MetricasDTO;
import com.sistema.puntoventas.modelo.moduloProducto.Platillo;
import com.sistema.puntoventas.service.EstadisticaService;
import com.sistema.puntoventas.service.PlatilloService;
import com.sistema.puntoventas.service.ProductoService;
import com.sistema.puntoventas.repository.impl.EstadisticasRepositoryImpl;
import com.sistema.puntoventas.repository.impl.ProductoRepositoryImpl;
import com.sistema.puntoventas.service.hilo.PlatilloTask;
import com.sistema.puntoventas.util.MensajesAlerta;
import com.sistema.puntoventas.util.MetricasUtil;
import com.sistema.puntoventas.util.FormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Pane;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

import static com.sistema.puntoventas.util.MensajesAlerta.mostrarMensaje;

/**
 * Controlador del panel principal de platillos.
 * Muestra la tabla de platillos con KPIs de métricas, permite agregar, editar,
 * eliminar y fabricar platillos.
 * Calcula el stock disponible en tiempo real (fabricables) al cargar la tabla.
 */
public class PanelPrincipalPlatillosController {

    @FXML
    private Label lblProductosActivos;

    @FXML
    private Label lblCategoriasActivas;

    @FXML
    private Label lblPlatillosActivos;

    @FXML
    private Label lblBajoStock;

    @FXML
    private Pane CardProductos;

    @FXML
    private Pane CardCategorias;

    @FXML
    private Pane CardActivos;

    @FXML
    private Pane CardBajoStock;

    @FXML
    private Button btnAgregarPlatillo;

    @FXML
    private Button btnEditarPlatillo;

    @FXML
    private Button btnEliminarPlatillo;

    @FXML
    private Button btnFabricarPlatillo;

    @FXML
    private Button btnVerPlatillos;

    @FXML
    private TableView<Platillo> tablePlatillos;

    @FXML
    private TableColumn<Platillo, Integer> colId;

    @FXML
    private TableColumn<Platillo, String> colNombre;

    @FXML
    private TableColumn<Platillo, String> colCategoria;

    @FXML
    private TableColumn<Platillo, Double> colPrecio;

    @FXML
    private TableColumn<Platillo, Double> colCostoProduccion;

    @FXML
    private TableColumn<Platillo, Boolean> colEstado;

    @FXML
    private TableColumn<Platillo, Integer> colStockActual;

    @FXML
    private TableColumn<Platillo, Integer> colFabricados;

    private PlatilloService platilloService;
    private ProductoService productoService;
    private EstadisticaService estadisticaService;
    private ObservableList<Platillo> listaPlatillos;
    private PlatilloTask platilloTask;
    private javafx.concurrent.Service<java.util.List<Platillo>> obtenerPlatillosConRecetaService;


    public PanelPrincipalPlatillosController() {
        this.platilloService = new PlatilloService();
        this.productoService = new ProductoService();
        this.estadisticaService = new EstadisticaService(new EstadisticasRepositoryImpl(), new ProductoRepositoryImpl());
    }

    /**
     * Configura las columnas de la tabla (estado como texto, precio formateado),
     * carga los platillos con stock calculado, métricas y asigna acciones a los botones.
     */
    public void initialize() {
        configurarTabla();
        configurarRowFactory();
        if(platilloTask == null){
            platilloTask = new PlatilloTask(platilloService);
        }
        configurarServicioPlatillos();
        cargarPlatillos();
        actualizarMetricas();


        // Configurar botones
        if (btnAgregarPlatillo != null) {
            btnAgregarPlatillo.setOnAction(event -> abrirFormularioAgregarPlatillo());
        }
        if (btnEditarPlatillo != null) {
            btnEditarPlatillo.setOnAction(this::editarPlatillo);
        }
        if (btnEliminarPlatillo != null) {
            btnEliminarPlatillo.setOnAction(event -> eliminarPlatillo());
        }
        if (btnFabricarPlatillo != null) {
            btnFabricarPlatillo.setOnAction(event -> fabricarPlatillo());
        }
        if (btnVerPlatillos != null) {
            btnVerPlatillos.setOnAction(event -> cargarPlatillos());
        }


    }

    private void configurarTabla() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));

        // Mismo estilo que productos para extraer el nombre de la categoría del objeto Categoria
        colCategoria.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getCategoria() != null
                        ? cellData.getValue().getCategoria().getNombreCategoria()
                        : "Sin Categoría")
        );

        colPrecio.setCellValueFactory(new PropertyValueFactory<>("precio"));
        colCostoProduccion.setCellValueFactory(new PropertyValueFactory<>("costoProduccion"));
        colCostoProduccion.setCellFactory(col -> new TableCell<Platillo, Double>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText((empty || value == null) ? null : "$ " + FormatUtil.formatoMoneda(value));
            }
        });
        colStockActual.setCellValueFactory(new PropertyValueFactory<>("stockActual"));
        colStockActual.setText("fabricables");

        colFabricados.setCellValueFactory(new PropertyValueFactory<>("fabricados"));

        colEstado.setCellValueFactory(cellData -> {
            boolean estado = cellData.getValue().isEstado();
            return new javafx.beans.property.SimpleBooleanProperty(estado);
        });

        // Configurar convertidores para mostrar texto en lugar de true/false
        colEstado.setCellFactory(column -> new TableCell<Platillo, Boolean>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item ? "Activo" : "Inactivo");
                }
            }
        });

        // Opcional: Formatear celdas de dinero (Style extra)
        colPrecio.setCellFactory(tc -> new TableCell<Platillo, Double>() {
            @Override
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty ? null : "$ " + FormatUtil.formatoMoneda(price));
            }
        });
    }

    private void configurarRowFactory() {
        tablePlatillos.setRowFactory(tv -> new TableRow<Platillo>() {
            @Override
            protected void updateItem(Platillo item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("row-inactivo");
                if (item == null || empty) {
                    return;
                }
                if (!item.isEstado()) {
                    getStyleClass().add("row-inactivo");
                }
            }
        });
    }

    /**
     * Carga la lista de platillos con receta completa, calcula el stock disponible
     * .
     */
    private void cargarPlatillos() {
       if(obtenerPlatillosConRecetaService != null){
           obtenerPlatillosConRecetaService.restart();
       }

    }

    /**
     * Carga la lista de platillos con receta completa en una tarea de segundo plano, que se le entregara a cargar platillos
     * y calcula los fabricables de platillo en tiempo real*/
    private void configurarServicioPlatillos(){
        obtenerPlatillosConRecetaService = platilloTask.obtenerPlatillosConRecetaCompleta();

        obtenerPlatillosConRecetaService.setOnSucceeded(event -> {
            System.out.println("Obteniendo platillos en segundo plano: " + Thread.currentThread().getName());
            List<Platillo> platillos = obtenerPlatillosConRecetaService.getValue();

            if (platillos == null || platillos.isEmpty()) {
                System.out.println("No se encontraron platillos");
                tablePlatillos.setItems(FXCollections.observableArrayList());
                return;
            }

            for (Platillo p : platillos) {
                try {
                    int fabricables = platilloService.calcularStockDisponibleTiempoReal(p);
                    p.setStockActual(fabricables);
                    System.out.println("Stock calculado para " + p.getNombre() + ": " + fabricables);

                } catch (Exception e) {
                    p.setStockActual(0);
                    System.err.println("No se pudo calcular el stock del " + p.getNombre() + ": " + e.getMessage());
                }
            }

            listaPlatillos = FXCollections.observableArrayList(platillos);
            tablePlatillos.setItems(listaPlatillos);
            System.out.println("Platillos cargados: " + listaPlatillos.size());
        });

        obtenerPlatillosConRecetaService.setOnFailed(event -> {
            Throwable e = obtenerPlatillosConRecetaService.getException();
            mostrarMensaje("Error", "Error al cargar platillos: " + e.getMessage(), Alert.AlertType.ERROR);

            if(e != null){
                e.printStackTrace();
            }
        });
    }

    /**
     * Abre el formulario de registro de platillo en una ventana modal.
     * Al cerrar, recarga la tabla de platillos y métricas.
     */
    private void abrirFormularioAgregarPlatillo() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sistema/puntoventas/PanelRegistroPlatillos.fxml"));
            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Agregar Platillo");
            stage.setScene(new Scene(root,1100,600));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.showAndWait();
            cargarPlatillos();
            actualizarMetricas();
        } catch (Exception e) {
            mostrarMensaje("Error", "Error al abrir formulario: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    /**
     * Abre el formulario de edición con los datos del platillo seleccionado.
     * Carga los ingredientes existentes en la tabla temporal del formulario.
     */
    private void editarPlatillo(javafx.event.ActionEvent event) {
        Platillo seleccionado = tablePlatillos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarMensaje("Advertencia", "Selecciona un platillo para editar", Alert.AlertType.WARNING);
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sistema/puntoventas/PanelRegistroPlatillos.fxml"));
            Parent root = loader.load();

            PanelRegistroPlatillosController controller = loader.getController();
            if (controller != null) {
                controller.cargarDatosParaEdicion(seleccionado);
            }

            Stage stage = new Stage();
            stage.setTitle("Editar Platillo");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.showAndWait();

            cargarPlatillos();
            actualizarMetricas();
        } catch (Exception e) {
            mostrarMensaje("Error", "Error al abrir formulario: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    /**
     * Abre el modal de fabricación con los datos del platillo seleccionado.
     * Muestra fabricados actuales, fabricables disponibles y campo de cantidad.
     */
    private void fabricarPlatillo() {
        Platillo seleccionado = tablePlatillos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarMensaje("Advertencia", "Selecciona un platillo para fabricar", Alert.AlertType.WARNING);
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sistema/puntoventas/PanelFabricarPlatillo.fxml"));
            Parent root = loader.load();

            PanelFabricarPlatilloController controller = loader.getController();
            if (controller != null) {
                controller.cargarDatosFabricacion(seleccionado);
            }

            Stage stage = new Stage();
            stage.setTitle("Fabricar Platillo");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.showAndWait();

            cargarPlatillos();
            actualizarMetricas();
        } catch (Exception e) {
            mostrarMensaje("Error", "Error al abrir formulario de fabricación: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    /**
     * Elimina el platillo seleccionado tras confirmación del usuario.
     * Si tiene asociaciones, muestra un aviso en lugar de eliminarlo.
     */
    private void eliminarPlatillo() {
        Platillo seleccionado = tablePlatillos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarMensaje("Advertencia", "Selecciona un platillo para eliminar", Alert.AlertType.WARNING);
            return;
        }

        boolean confirmar = MensajesAlerta.mostrarConfirmacion("Confirmación", "¿Estás seguro de que deseas eliminar este platillo?", Alert.AlertType.CONFIRMATION);
        if (confirmar) {
            try {
                String resultado = platilloService.eliminarPlatillo(seleccionado.getId());

                if ("ELIMINADO".equalsIgnoreCase(resultado)) {
                    mostrarMensaje("Éxito", "Platillo eliminado correctamente", Alert.AlertType.INFORMATION);
                } else {
                    mostrarMensaje("Aviso", resultado, Alert.AlertType.WARNING);
                }

                cargarPlatillos();
                actualizarMetricas();
            } catch (Exception e) {
                mostrarMensaje("Error", "Error al eliminar platillo: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        }
    }


    private void actualizarMetricas() {
        try {
            MetricasUtil.actualizarCards(estadisticaService, lblProductosActivos,
                    lblCategoriasActivas, lblPlatillosActivos, lblBajoStock);
        } catch (Exception e) {
            System.err.println("Error al actualizar métricas: " + e.getMessage());
        }
    }
}
