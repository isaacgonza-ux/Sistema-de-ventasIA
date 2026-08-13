package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.modelo.MovimientoInventario;
import com.sistema.puntoventas.modelo.TipoMovimiento;
import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.repository.impl.MovimientoRepositoryImpl;
import com.sistema.puntoventas.repository.impl.ProductoRepositoryImpl;
import com.sistema.puntoventas.service.InventarioService;

import com.sistema.puntoventas.controller.LoginController;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.util.Duration;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Side;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * Controlador del panel de inventario.
 * Permite registrar movimientos de inventario (entradas/salidas) con autocomplete de productos,
 * muestra el historial de movimientos con formato de fecha y KPIs de inventario.
 */
public class PanelInventarioController implements Initializable {

    // --- ELEMENTOS DE LA INTERFAZ ---
    @FXML private Button BtnRegistrarMovimiento;
    @FXML private ComboBox<TipoMovimiento> CmbComboBox;
    @FXML private TextField TxtCantidad;
    @FXML private TextArea TxtMotivo;
    @FXML private TextField TxtProductoNombre;

    @FXML private TableView<MovimientoInventario> tablaMovimientos;

    // Cambiado de String a LocalDateTime para que coincida con tu Modelo
    @FXML private TableColumn<MovimientoInventario, LocalDateTime> ColFechaHora;

    @FXML private TableColumn<MovimientoInventario, String> ColProducto;
    @FXML private TableColumn<MovimientoInventario, String> ColTipo;
    @FXML private TableColumn<MovimientoInventario, Integer> ColCantidad;
    @FXML private TableColumn<MovimientoInventario, String> ColMotivo;
    @FXML private TableColumn<MovimientoInventario, String> ColUsuario;

    // Tarjetas y KPIs
    @FXML private Label lblTotalProductos;
    @FXML private Label lblMovimientoHoy;
    @FXML private Label lblAlertaStock;

    private final ContextMenu contextMenu = new ContextMenu();
    private final List<Producto> productosDisponibles = new ArrayList<>();
    private PauseTransition pausa;

    // --- VARIABLES DEL BACKEND ---
    private MovimientoRepositoryImpl movimientoRepo;
    private ProductoRepositoryImpl productoRepo;
    private InventarioService inventarioService;

    /**
     * Inicializa repositorios, configura el ComboBox de tipos de movimiento,
     * mapea las columnas de la tabla con formato de fecha, carga el historial
     * y configura el autocomplete de productos.
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // 1. Inicializar Repositorios y Servicios
        movimientoRepo = new MovimientoRepositoryImpl();
        productoRepo = new ProductoRepositoryImpl();
        // Conectar el repositorio de productos al de movimientos
        movimientoRepo.setProductoRepo(productoRepo);
        inventarioService = new InventarioService(movimientoRepo, productoRepo);
        pausa = new PauseTransition(Duration.millis(250));

        // 2. Configurar el ComboBox con los valores del Enum
        CmbComboBox.setItems(FXCollections.observableArrayList(TipoMovimiento.values()));

        // 3. Configurar las columnas de la tabla
        ColFechaHora.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        ColProducto.setCellValueFactory(new PropertyValueFactory<>("nombreProducto"));
        ColTipo.setCellValueFactory(new PropertyValueFactory<>("tipoMovimiento"));
        ColCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        ColMotivo.setCellValueFactory(new PropertyValueFactory<>("motivo"));
        ColUsuario.setCellValueFactory(new PropertyValueFactory<>("nombreUsuario"));

        // --- BLOQUE AGREGADO: Formato de fecha elegante ---
        ColFechaHora.setCellFactory(columna -> new TableCell<MovimientoInventario, LocalDateTime>() {
            @Override
            protected void updateItem(LocalDateTime fecha, boolean vacio) {
                super.updateItem(fecha, vacio);
                if (vacio || fecha == null) {
                    setText(null);
                } else {
                    // Formato: Día/Mes/Año Hora:Minutos
                    DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                    setText(fecha.format(formato));
                }
            }
        });

        // 4. Cargar los datos desde la BD
        cargarHistorial();

        // 5. Cargar productos para el autocomplete
        cargarProductos();

        // 6. Configurar debounce para autocomplete
        pausa = new PauseTransition(Duration.millis(250));

        // 7. Configurar autocomplete en el campo de producto
        configurarAutoComplete();

        // 8. Asignar la acción al botón directamente aquí
        BtnRegistrarMovimiento.setOnAction(this::registrarMovimientoAction);
    }

    // --- MÉTODOS DE LÓGICA ---

    private void cargarHistorial() {
        List<MovimientoInventario> ultimosMovimientos = movimientoRepo.obtenerUltimosMovimientos();
        ObservableList<MovimientoInventario> datosTabla = FXCollections.observableArrayList(ultimosMovimientos);
        tablaMovimientos.setItems(datosTabla);
    }

    private void cargarProductos() {
        productosDisponibles.clear();
        productosDisponibles.addAll(productoRepo.obtenerProductos());
    }

    private void configurarAutoComplete() {
        TxtProductoNombre.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isBlank()) {
                contextMenu.hide();
                return;
            }

            pausa.setOnFinished(e -> ejecutarBusquedaInventario(newVal.trim().toLowerCase()));
            pausa.playFromStart();
        });

        TxtProductoNombre.focusedProperty().addListener((obs, oldVal, isFocused) -> {
            if (!isFocused) contextMenu.hide();
        });
    }

    private void ejecutarBusquedaInventario(String filtro) {
        List<String> sugerencias = productosDisponibles.stream()
            .map(Producto::getNombre)
            .filter(n -> n.toLowerCase().contains(filtro))
            .collect(Collectors.toList());

        if (sugerencias.isEmpty()) {
            contextMenu.hide();
            return;
        }

        contextMenu.getItems().clear();
        for (String s : sugerencias) {
            MenuItem item = new MenuItem(s);
            item.setOnAction(e -> {
                TxtProductoNombre.setText(s);
                TxtProductoNombre.positionCaret(s.length());
                contextMenu.hide();
            });
            contextMenu.getItems().add(item);
        }
        contextMenu.show(TxtProductoNombre, Side.BOTTOM, 0, 0);
    }

    /**
     * Registra un movimiento de inventario validando campos obligatorios,
     * resolviendo el producto por nombre o ID y delegando al servicio.
     * Actualiza la tabla insertando el nuevo movimiento al inicio.
     */
    private void registrarMovimientoAction(ActionEvent event) {
        try {
            // VALIDACIÓN: Campos incompletos
            if (TxtProductoNombre.getText().isEmpty() || TxtCantidad.getText().isEmpty() || CmbComboBox.getValue() == null) {
                mostrarAlerta("Error", "Campos incompletos", "Por favor llena el Producto, Cantidad y Tipo de Movimiento.", Alert.AlertType.WARNING);
                return;
            }

            // RECOLECTAR DATOS DE LA UI (controller "tonto")
            int idProducto = obtenerIdProducto(TxtProductoNombre.getText());
            if (idProducto == -1) {
                mostrarAlerta("Error", "Producto no encontrado", "El producto ingresado no existe en la base de datos.", Alert.AlertType.WARNING);
                return;
            }

            int cantidad = Integer.parseInt(TxtCantidad.getText());
            TipoMovimiento tipo = CmbComboBox.getValue();
            String motivo = TxtMotivo.getText() != null ? TxtMotivo.getText() : "Sin motivo";
            int idUsuario = LoginController.usuarioLogueado.getId();
            String nombreUsuario = LoginController.usuarioLogueado.getNombre();

            // LLAMAR AL SERVICIO - El servicio maneja TODO (creación, fecha, validación, BD)
            MovimientoInventario movimientoCreado = inventarioService.registrarMovimientoInventario(
                    idProducto, tipo, cantidad, motivo, idUsuario, nombreUsuario);

            // VERIFICAR RESULTADO
            if (movimientoCreado != null) {
                mostrarAlerta("Éxito", "Movimiento Registrado", "El inventario se ha actualizado correctamente.", Alert.AlertType.INFORMATION);

                // LIMPIAR FORMULARIO
                TxtProductoNombre.clear();
                TxtCantidad.clear();
                TxtMotivo.clear();
                CmbComboBox.getSelectionModel().clearSelection();

                // ACTUALIZAR TABLA: Añadir el movimiento creado (ya tiene la fecha del servidor)
                ObservableList<MovimientoInventario> elementos = tablaMovimientos.getItems();
                if (elementos == null) {
                    elementos = FXCollections.observableArrayList();
                    tablaMovimientos.setItems(elementos);
                }
                elementos.add(0, movimientoCreado); // Añadir al principio
                tablaMovimientos.refresh();
                tablaMovimientos.scrollTo(0); // Asegurar que sea visible
            } else {
                mostrarAlerta("Error", "Error en Base de Datos", "No se pudo registrar el movimiento.", Alert.AlertType.ERROR);
            }

        } catch (NumberFormatException e) {
            mostrarAlerta("Error de formato", "Datos inválidos", "La Cantidad debe ser un número entero.", Alert.AlertType.ERROR);
        } catch (Exception e) {
            mostrarAlerta("Error fatal", "Excepción", e.getMessage(), Alert.AlertType.ERROR);
            e.printStackTrace();
        }
    }

    // Método para obtener el ID del producto por nombre o por ID directo
    private int obtenerIdProducto(String entrada) {
        try {
            // Intentar como número (ID directo)
            return Integer.parseInt(entrada);
        } catch (NumberFormatException e) {
            // Si no es número, buscar por nombre
            List<com.sistema.puntoventas.modelo.moduloProducto.Producto> productos = productoRepo.obtenerProductoPorNombre(entrada);
            if (!productos.isEmpty()) {
                return productos.get(0).getId();
            }
            return -1;
        }
    }

    private void mostrarAlerta(String titulo, String encabezado, String contenido, Alert.AlertType tipo) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(encabezado);
        alerta.setContentText(contenido);
        alerta.showAndWait();
    }
}