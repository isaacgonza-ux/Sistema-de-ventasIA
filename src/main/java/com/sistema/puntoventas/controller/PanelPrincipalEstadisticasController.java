package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.modelo.*;
import com.sistema.puntoventas.util.FormatUtil;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    @FXML
    private TableView<BalanceFinancieroDTO> tableResumenMensual;

    @FXML
    private ScrollPane scrollPane;

    @FXML
    private TableColumn<BalanceFinancieroDTO, String> colMes;

    @FXML
    private TableColumn<BalanceFinancieroDTO, Double> colIngresosMensuales;

    @FXML
    private TableColumn<BalanceFinancieroDTO, Double> colGastosMensuales;

    @FXML
    private TableColumn<BalanceFinancieroDTO, Double> colPerdidasMensuales;

    @FXML
    private TableColumn<BalanceFinancieroDTO, Double> colUtilidadMensual;

    private EstadisticaService estadisticaService;
    private Timeline actualizacionAutomatica;
    private static final int INTERVALO_ACTUALIZACION = 30; // segundos

    private static final Map<String, String> MESES_ES = new HashMap<>();
    static {
        MESES_ES.put("01", "Enero"); MESES_ES.put("02", "Febrero");
        MESES_ES.put("03", "Marzo"); MESES_ES.put("04", "Abril");
        MESES_ES.put("05", "Mayo"); MESES_ES.put("06", "Junio");
        MESES_ES.put("07", "Julio"); MESES_ES.put("08", "Agosto");
        MESES_ES.put("09", "Septiembre"); MESES_ES.put("10", "Octubre");
        MESES_ES.put("11", "Noviembre"); MESES_ES.put("12", "Diciembre");
    }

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

        // Configurar velocidad de scroll
        configurarScrollVelocidad();

        // Cargar datos iniciales
        cargarReporteFinanciero();
        cargarRankingProductos();
        cargarVentasUsuarios();
        cargarHistorialActividad();
        cargarResumenMensual();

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
            cargarResumenMensual();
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

    /**
     * Configura la velocidad de scroll del panel usando un filtro de eventos
     * que multiplica el delta del mouse por un factor de aceleración.
     */
    private void configurarScrollVelocidad() {
        if (scrollPane == null) return;
        scrollPane.addEventFilter(javafx.scene.input.ScrollEvent.SCROLL, e -> {
            double factor = 4.0;
            double delta = e.getDeltaY();
            double contenido = scrollPane.getContent().boundsInLocalProperty().get().getHeight();
            if (contenido > 0) {
                double nuevoValor = scrollPane.getVvalue() - (delta / contenido) * factor;
                scrollPane.setVvalue(Math.max(0, Math.min(1, nuevoValor)));
            }
            e.consume();
        });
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

        if (colMes != null) {
            colMes.setCellValueFactory(new PropertyValueFactory<>("periodo"));
            colMes.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String value, boolean empty) {
                    super.updateItem(value, empty);
                    if (empty || value == null) {
                        setText(null);
                    } else {
                        String[] partes = value.split("-");
                        String nombreMes = MESES_ES.getOrDefault(partes[1], partes[1]);
                        setText(nombreMes + " " + partes[0]);
                    }
                }
            });
        }

        if (colIngresosMensuales != null) {
            colIngresosMensuales.setCellValueFactory(new PropertyValueFactory<>("ingresosTotales"));
            colIngresosMensuales.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(Double value, boolean empty) {
                    super.updateItem(value, empty);
                    setText((empty || value == null) ? null : "$ " + FormatUtil.formatoMoneda(value));
                }
            });
        }

        if (colGastosMensuales != null) {
            colGastosMensuales.setCellValueFactory(new PropertyValueFactory<>("gastosTotales"));
            colGastosMensuales.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(Double value, boolean empty) {
                    super.updateItem(value, empty);
                    setText((empty || value == null) ? null : "$ " + FormatUtil.formatoMoneda(value));
                }
            });
        }

        if (colPerdidasMensuales != null) {
            colPerdidasMensuales.setCellValueFactory(new PropertyValueFactory<>("perdidasTotales"));
            colPerdidasMensuales.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(Double value, boolean empty) {
                    super.updateItem(value, empty);
                    setText((empty || value == null) ? null : "$ " + FormatUtil.formatoMoneda(value));
                }
            });
        }

        if (colUtilidadMensual != null) {
            colUtilidadMensual.setCellValueFactory(new PropertyValueFactory<>("utilidadNeta"));
            colUtilidadMensual.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(Double value, boolean empty) {
                    super.updateItem(value, empty);
                    if (empty || value == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText("$ " + FormatUtil.formatoMoneda(value));
                        setStyle(value >= 0 ? "-fx-text-fill: #2D5F56;" : "-fx-text-fill: #D4614A;");
                    }
                }
            });
        }

        if (tableResumenMensual != null) {
            tableResumenMensual.setPlaceholder(new Label("No hay datos mensuales para mostrar."));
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
            lblIngresosTotales.setText("$ " + FormatUtil.formatoMoneda(reporte.getIngresosTotales()));
            lblPerdidasTotales.setText("$ " + FormatUtil.formatoMoneda(reporte.getPerdidasTotales()));
            lblGastosTotales.setText("$ " + FormatUtil.formatoMoneda(reporte.getGastosTotales()));
            lblUtilidadNeta.setText("$ " + FormatUtil.formatoMoneda(reporte.getUtilidadNeta()));

            double ticketPromedio = reporte.getIngresosTotales() > 0 ? reporte.getIngresosTotales() / 20.0 : 0;
            lblTicketPromedio.setText("$ " + FormatUtil.formatoMoneda(ticketPromedio));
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

    /**
     * Carga el resumen financiero de los últimos 6 meses en la tabla correspondiente.
     */
    private void cargarResumenMensual() {
        if (tableResumenMensual == null) return;

        List<BalanceFinancieroDTO> balances = estadisticaService.obtenerBalanceMensual(6);

        if (balances == null || balances.isEmpty()) {
            tableResumenMensual.getItems().clear();
            return;
        }

        tableResumenMensual.getItems().setAll(balances);
    }
}
