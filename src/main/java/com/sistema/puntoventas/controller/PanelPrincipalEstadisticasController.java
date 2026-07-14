package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.modelo.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import com.sistema.puntoventas.modelo.moduloProducto.RankingProductosDTO;
import com.sistema.puntoventas.repository.IEstadisticasRepository;
import com.sistema.puntoventas.repository.moduloProductos.IProductoRepository;
import com.sistema.puntoventas.repository.impl.EstadisticasRepositoryImpl;
import com.sistema.puntoventas.repository.impl.ProductoRepositoryImpl;
import com.sistema.puntoventas.service.EstadisticaService;

import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;
import javafx.concurrent.Task;
import javafx.application.Platform;

/**
 * Controlador del panel de estadísticas y predicciones.
 * Muestra reporte financiero (ingresos, pérdidas, utilidad neta, ticket promedio),
 * ranking de productos más vendidos, ventas por vendedor, actividad reciente
 * y predicción de stock con alertas de riesgo.
 * Actualiza automáticamente los datos cada 30 segundos.
 */
public class PanelPrincipalEstadisticasController implements Initializable {

    @FXML
    private Label lblIngresosTotales;

    @FXML
    private Label lblUtilidadNeta;

    @FXML
    private Label lblPerdidasTotales;

    @FXML
    private Label lblGastosTotales;

    @FXML
    private Label lblTicketPromedio;

    @FXML
    private TableView<RankingProductosDTO> tableRankingProductos;

    @FXML
    private TableColumn<RankingProductosDTO, String> colRankingProducto;

    @FXML
    private TableColumn<RankingProductosDTO, Integer> colRankingCantidad;

    @FXML
    private VBox vboxVentasUsuarios;

    @FXML
    private TableView<String> tableActividadReciente;

    @FXML
    private TableColumn<String, String> colActividadReciente;

    @FXML
    private TableView<PrediccionStockDTO> tablePrediccionStock;

    @FXML
    private TableColumn<PrediccionStockDTO, String> colNombre;

    @FXML
    private TableColumn<PrediccionStockDTO, Integer> colStockActual;

    @FXML
    private TableColumn<PrediccionStockDTO, Integer> colDiasRestantes;

    @FXML
    private TableColumn<PrediccionStockDTO, Double> colIndiceRiesgo;

    @FXML
    private TableColumn<PrediccionStockDTO, Integer> colSugerenciaCompra;

    @FXML
    private Button btnEjecutarPrediccion;

    private EstadisticaService estadisticaService;
    private Timeline actualizacionAutomatica;
    private static final int INTERVALO_ACTUALIZACION = 30; // segundos

    /**
     * Inicializa las columnas de predicción y ranking, carga los datos financieros,
     * el ranking de productos, ventas por vendedor, actividad reciente
     * e inicia la actualización automática periódica.
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        IEstadisticasRepository estadisticasRepository = new EstadisticasRepositoryImpl();
        IProductoRepository productoRepository = new ProductoRepositoryImpl();
        this.estadisticaService = new EstadisticaService(estadisticasRepository, productoRepository);

        // Configurar columnas de la tabla
        configurarColumnasTabla();

        // Cargar datos iniciales
        cargarReporteFinanciero();
        cargarRankingProductos();
        cargarVentasUsuarios();
        cargarHistorialActividad();

        // Iniciar actualización automática en tiempo real
        iniciarActualizacionAutomatica();
    }

    private void iniciarActualizacionAutomatica() {
        // Crear Timeline que se ejecuta cada 30 segundos
        actualizacionAutomatica = new Timeline(new KeyFrame(Duration.seconds(INTERVALO_ACTUALIZACION), event -> {
            cargarReporteFinanciero();
            cargarRankingProductos();
            cargarVentasUsuarios();
            cargarHistorialActividad();
        }));
        
        // El Timeline se repite indefinidamente
        actualizacionAutomatica.setCycleCount(Timeline.INDEFINITE);
        actualizacionAutomatica.play();
    }

    /**
     * Detiene la actualización automática periódica del panel.
     */
    public void detenerActualizacion() {
        if (actualizacionAutomatica != null) {
            actualizacionAutomatica.stop();
        }
    }

    private void configurarColumnasTabla() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombreProducto"));
        colStockActual.setCellValueFactory(new PropertyValueFactory<>("stockActual"));
        colDiasRestantes.setCellValueFactory(new PropertyValueFactory<>("diasParaAgotarse"));
        colIndiceRiesgo.setCellValueFactory(new PropertyValueFactory<>("indiceRiesgo"));
        colIndiceRiesgo.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                } else {
                    if (value >= 0.7) setText("ALTO");
                    else if (value >= 0.4) setText("MEDIO");
                    else setText("BAJO");
                }
            }
        });

        colSugerenciaCompra.setCellValueFactory(new PropertyValueFactory<>("cantidadSugerida"));
        colSugerenciaCompra.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer value, boolean empty) {
                super.updateItem(value, empty);
                setText((empty || value == null) ? null : "Comprar " + value + " u.");
            }
        });

        if (colRankingProducto != null && colRankingCantidad != null) {
            colRankingProducto.setCellValueFactory(new PropertyValueFactory<>("nombreProducto"));
            colRankingCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidadVendida"));
        }

        if (tableRankingProductos != null) {
            tableRankingProductos.setPlaceholder(new Label("No hay ventas registradas aún."));
        }

        if (tableActividadReciente != null && colActividadReciente != null) {
            colActividadReciente.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue()));
            tableActividadReciente.setPlaceholder(new Label("No hay actividad reciente registrada."));
        }
    }

    /**
     * Carga el reporte financiero del mes actual (ingresos, pérdidas, utilidad neta)
     * y calcula el ticket promedio estimado.
     */
    private void cargarReporteFinanciero() {
        String periodo = LocalDate.now().toString().substring(0, 7);

        BalanceFinancieroDTO reporte = estadisticaService.obtenerBalance(periodo);

        if (lblIngresosTotales != null && lblUtilidadNeta != null && lblPerdidasTotales != null && lblGastosTotales != null && lblTicketPromedio != null) {
            lblIngresosTotales.setText(String.format("$ %.1f", reporte.getIngresosTotales()));
            lblPerdidasTotales.setText(String.format("$ %.1f", reporte.getPerdidasTotales()));
            lblGastosTotales.setText(String.format("$ %.1f", reporte.getGastosTotales()));
            lblUtilidadNeta.setText(String.format("$ %.1f", reporte.getUtilidadNeta()));

            // Calcular ticket promedio: ingresos / cantidad de transacciones (estimado)
            double ticketPromedio = reporte.getIngresosTotales() > 0 ? reporte.getIngresosTotales() / 20.0 : 0;
            lblTicketPromedio.setText(String.format("$ %.2f", ticketPromedio));
        }
    }

    /**
     * Ejecuta la predicción de stock en un hilo background y actualiza la tabla
     * de predicciones con los resultados (días restantes, índice de riesgo, cantidad sugerida).
     */
    @FXML
    private void handleEjecutarPrediccion() {
        btnEjecutarPrediccion.setDisable(true);
        Task<List<PrediccionStockDTO>> task = new Task<>() {
            @Override
            protected List<PrediccionStockDTO> call() {
                return estadisticaService.ejecutarPrediccionStock();
            }
        };
        task.setOnSucceeded(evt -> {
            List<PrediccionStockDTO> predicciones = task.getValue();
            Platform.runLater(() -> {
                if (predicciones != null && !predicciones.isEmpty())
                    tablePrediccionStock.getItems().setAll(predicciones);
                else
                    tablePrediccionStock.getItems().clear();
                btnEjecutarPrediccion.setDisable(false);
            });
        });
        task.setOnFailed(evt -> {
            System.err.println("Error en predicción: " + task.getException().getMessage());
            Platform.runLater(() -> btnEjecutarPrediccion.setDisable(false));
        });
        new Thread(task, "Prediccion-Worker").start();
    }

    /**
     * Carga el ranking de los 5 vendedores con más ventas en un VBox dinámico.
     */
    private void cargarVentasUsuarios() {
        vboxVentasUsuarios.getChildren().clear();

        List<RankingVendedoresDTO> rankingVendedores = estadisticaService.obtenerRankingVendedores(5);

        if(rankingVendedores.isEmpty()){
            vboxVentasUsuarios.getChildren().add(new Label("No hay datos de ventas por usuario para mostrar."));
            return;
        }

        for (RankingVendedoresDTO vendedor : rankingVendedores){
            Label lbl = new Label(vendedor.getNombreVendedor() + " — " + vendedor.getCantidadVentas() + " ventas");
            vboxVentasUsuarios.getChildren().add(lbl);
        }

    }

    /**
     * Carga el top 5 de productos más vendidos en la tabla de ranking.
     */
    private void cargarRankingProductos() {
        List<RankingProductosDTO> topProductos = estadisticaService.obtenerRankingProductos(5);

        if (tableRankingProductos == null) {
            return;
        }

        if (topProductos.isEmpty()) {
            tableRankingProductos.getItems().clear();
            return;
        }

        tableRankingProductos.getItems().setAll(topProductos);
    }

    /**
     * Carga las últimas 20 entradas de actividad reciente del sistema en la tabla correspondiente.
     */
    private void cargarHistorialActividad() {
        List<String> actividades = estadisticaService.obtenerUltimasActividades(20);

        if (tableActividadReciente == null) {
            return;
        }

        if (actividades == null || actividades.isEmpty()) {
            tableActividadReciente.getItems().clear();
            return;
        }

        tableActividadReciente.setItems(FXCollections.observableArrayList(actividades));
    }
}
