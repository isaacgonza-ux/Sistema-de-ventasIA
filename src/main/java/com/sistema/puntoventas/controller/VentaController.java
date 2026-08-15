package com.sistema.puntoventas.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.modelo.moduloProducto.TipoProducto;
import com.sistema.puntoventas.modelo.moduloProducto.Platillo;
import com.sistema.puntoventas.modelo.venta;
import com.sistema.puntoventas.modelo.ventaAplicacion;
import com.sistema.puntoventas.service.hilo.VentaTask;
import com.sistema.puntoventas.util.FormatUtil;
import com.sistema.puntoventas.service.PlatilloService;
import com.sistema.puntoventas.service.ProductoService;
import com.sistema.puntoventas.service.UsuarioService;
import com.sistema.puntoventas.service.VentaService;
import com.sistema.puntoventas.util.AlertaCamposVacios;
import com.sistema.puntoventas.util.MensajesAlerta;

import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.concurrent.Service;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Side;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Controlador principal del módulo de ventas.
 * Gestiona el registro de ventas con autocomplete de productos/platillos,
 * cálculo automático de total, persistencia en BD y descuento de stock.
 * Soporta ventas múltiples en tabla temporal, carga de historial por fecha
 * y apertura de detalle de venta con doble clic.
 */
public class VentaController {

    // --- Componentes de la Interfaz (FXML) ---
    @FXML private TableView<ventaAplicacion> idTablaVentas;
    @FXML private TableColumn<ventaAplicacion, String> ColFecha;
    @FXML private TableColumn<ventaAplicacion, String> ColProductos;
    @FXML private TableColumn<ventaAplicacion, Integer> ColCantidad;
    @FXML private TableColumn<ventaAplicacion, String> ColTipoPago;
    @FXML private TableColumn<ventaAplicacion, String> ColTotalVenta;
    @FXML private TableColumn<ventaAplicacion, String> ColDescripcion;

    @FXML private TextField textFieldProducto;
    @FXML private TextField textfieldDescripcion;
    @FXML private TextField textfieldFecha;
    @FXML private ComboBox<String> cmbTipoPago;
    @FXML private TextField textfieldTotal;
    @FXML private TextField textfieldCantidad;
    @FXML private Button btnAnularVenta;
    @FXML private TableColumn<ventaAplicacion, String> ColTotalUnitario;
    @FXML private Label lblTotalVenta;

    @FXML private TableView<ventaAplicacion> tablaHistorialVentas;
    @FXML private TableColumn<ventaAplicacion, String> colHistFecha;
    @FXML private TableColumn<ventaAplicacion, String> colHistProductos;
    @FXML private TableColumn<ventaAplicacion, String> colHistTipoPago;
    @FXML private TableColumn<ventaAplicacion, String> colHistTotal;
    @FXML private TableColumn<ventaAplicacion, String> colHistDescripcion;

    // --- Servicios y Estado del Controlador ---
    private final VentaService ventaService = new VentaService();
    private final UsuarioService usuarioService = new UsuarioService();
    private ProductoService productoService = new ProductoService();
    private final PlatilloService platilloService = new PlatilloService();

    private final List<Producto> productosDisponibles = new ArrayList<>();
    private final List<Platillo> platillosDisponibles = new ArrayList<>();

    // Listas para almacenar lo que se ingresa manualmente en la sesión actual
    private final List<Producto> productosAgregados = new ArrayList<>();
    private final List<Platillo> platillosAgregados = new ArrayList<>();
    private final ContextMenu contextMenu = new ContextMenu();
    private PauseTransition pausa;

    //Tareas en segundo plano

    private VentaTask ventaTask;
    private Service<List<ventaAplicacion>> traerVentasService;

    /**
     * Configura las columnas de ambas tablas (venta actual e historial),
     * carga catálogos de productos y platillos, establece autocomplete,
     * cálculo automático de total, validación de campos y listener de doble clic
     * para abrir detalle de venta.
     */
    @FXML
    public void initialize() {

        if(ventaTask == null){
            ventaTask = new VentaTask(ventaService);
        }
        configurarColumnasTabla();
        inicializarFechaActual();
        cargarCatalogos();
        pausa = new PauseTransition(Duration.millis(250));
        configurarAutoComplete();
        configurarCalculoTotal();

        //para la primera vez que carga la vista, marca en rojo el textfield si no hay texto
        AlertaCamposVacios.resaltarSiVacio(textFieldProducto, textfieldTotal, textfieldFecha, textfieldCantidad);

        // Configurar validación automática para los campos requeridos usando resaltarSiVacio
        AlertaCamposVacios.configurarValidacionAutomatica(textFieldProducto, textfieldTotal, textfieldFecha, textfieldCantidad);

        cmbTipoPago.setItems(FXCollections.observableArrayList("Efectivo", "Transferencia", "Débito", "Crédito"));
        cmbTipoPago.setValue("Efectivo");

        configurarColumnasHistorial();

        idTablaVentas.getItems().addListener((ListChangeListener<ventaAplicacion>) c -> actualizarTotalLabel());

        tablaHistorialVentas.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                ventaAplicacion seleccionada = tablaHistorialVentas.getSelectionModel().getSelectedItem();
                if (seleccionada != null) {
                    abrirDetalleVenta(seleccionada);
                }
            }
        });
    }



    /**
     * Configura el mapeo de las celdas y el redimensionamiento de las columnas.
     */
    private void configurarColumnasTabla() {
        ColFecha.prefWidthProperty().bind(idTablaVentas.widthProperty().multiply(0.15));
        ColProductos.prefWidthProperty().bind(idTablaVentas.widthProperty().multiply(0.17));
        ColCantidad.prefWidthProperty().bind(idTablaVentas.widthProperty().multiply(0.08));
        ColTotalUnitario.prefWidthProperty().bind(idTablaVentas.widthProperty().multiply(0.15));
        ColTipoPago.prefWidthProperty().bind(idTablaVentas.widthProperty().multiply(0.15));
        ColTotalVenta.prefWidthProperty().bind(idTablaVentas.widthProperty().multiply(0.15));
        ColDescripcion.prefWidthProperty().bind(idTablaVentas.widthProperty().multiply(0.15));

        ColFecha.setCellValueFactory(cellData ->
            new SimpleStringProperty(cellData.getValue().getVenta().getFechaHora()));
        ColTotalVenta.setCellValueFactory(cellData ->
            new SimpleStringProperty(FormatUtil.formatoMoneda(cellData.getValue().getVenta().getTotalVenta())));
        ColTotalUnitario.setCellValueFactory(cellData ->
            new SimpleStringProperty(FormatUtil.formatoMoneda(cellData.getValue().getPrecioUnitario())));
        ColProductos.setCellValueFactory(cellData ->
            new SimpleObjectProperty<>(cellData.getValue().getNombreProducto()));
        ColCantidad.setCellValueFactory(cellData ->
            new SimpleObjectProperty<>(cellData.getValue().getVenta().getCantidad()));
        ColDescripcion.setCellValueFactory(cellData ->
            new SimpleStringProperty(cellData.getValue().getVenta().getDescripcion()));
        ColTipoPago.setCellValueFactory(cellData ->
            new SimpleStringProperty(cellData.getValue().getVenta().getTipoPago()));
    }

    private void configurarColumnasHistorial() {
        colHistFecha.prefWidthProperty().bind(tablaHistorialVentas.widthProperty().multiply(0.2));
        colHistProductos.prefWidthProperty().bind(tablaHistorialVentas.widthProperty().multiply(0.2));
        colHistTipoPago.prefWidthProperty().bind(tablaHistorialVentas.widthProperty().multiply(0.2));
        colHistTotal.prefWidthProperty().bind(tablaHistorialVentas.widthProperty().multiply(0.2));
        colHistDescripcion.prefWidthProperty().bind(tablaHistorialVentas.widthProperty().multiply(0.2));

        colHistFecha.setCellValueFactory(cellData ->
            new SimpleStringProperty(cellData.getValue().getVenta().getFechaHora()));
        colHistTotal.setCellValueFactory(cellData ->
            new SimpleStringProperty(FormatUtil.formatoMoneda(cellData.getValue().getVenta().getTotalVenta())));
        colHistProductos.setCellValueFactory(cellData ->
            new SimpleObjectProperty<>(cellData.getValue().getNombreProducto()));
        colHistDescripcion.setCellValueFactory(cellData ->
            new SimpleStringProperty(cellData.getValue().getVenta().getDescripcion()));
        colHistTipoPago.setCellValueFactory(cellData ->
            new SimpleStringProperty(cellData.getValue().getVenta().getTipoPago()));
    }

    private void actualizarTotalLabel() {
        double total = idTablaVentas.getItems().stream()
            .mapToDouble(va -> va.getVenta().getTotalVenta())
            .sum();
        lblTotalVenta.setText(FormatUtil.formatoMoneda(total));
    }

    private void inicializarFechaActual() {
        LocalDateTime ahora = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        textfieldFecha.setText(ahora.format(formatter));
    }

    private void cargarCatalogos() {
        productosDisponibles.clear();
        productosDisponibles.addAll(this.productoService.obtenerProductos());

        try {
            platillosDisponibles.clear();
            platillosDisponibles.addAll(this.platilloService.obtenerPlatillosConRecetaCompleta());
        } catch (Exception e) {
            System.err.println("Error al cargar catálogo de platillos: " + e.getMessage());
        }
    }

    /**
     * Valida el formulario, resuelve productos/platillos del texto ingresado,
     * multiplica por la cantidad y agrega la venta a la tabla temporal.
     */
    @FXML
    void agregarVenta(ActionEvent event) {
        if (esFormularioInvalido()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos",
                "Por favor, complete todos los campos requeridos.");
            return;
        }

        try {
            int cantidad = leerCantidad();

            ventaAplicacion tempVA = new ventaAplicacion();
            ventaService.resolverItemsVenta(textFieldProducto.getText(), productosDisponibles, platillosDisponibles, tempVA);

            VentaService.ResultadoValidacionStock resultado = ventaService.validarStockDisponible(
                tempVA.getDetalleVentas(), tempVA.getDetallePlatillos(), cantidad);

            if (resultado.hayBloqueos()) {
                String mensaje = "No se puede agregar:\n- " + String.join("\n- ", resultado.bloqueos());
                mostrarAlerta(Alert.AlertType.ERROR, "Sin stock", mensaje);
                return;
            }

            if (resultado.hayAdvertencias()) {
                String mensaje = "Stock parcial:\n- " + String.join("\n- ", resultado.advertencias());
                mostrarAlerta(Alert.AlertType.WARNING, "Stock insuficiente", mensaje);
            }

            List<Producto> productosMultiplicados = new ArrayList<>();
            for (Producto p : tempVA.getDetalleVentas()) {
                for (int i = 0; i < cantidad; i++) productosMultiplicados.add(p);
            }
            List<Platillo> platillosMultiplicados = new ArrayList<>();
            for (Platillo pl : tempVA.getDetallePlatillos()) {
                for (int i = 0; i < cantidad; i++) platillosMultiplicados.add(pl);
            }

            ventaAplicacion nuevaVentaApp = ventaService.procesarNuevaVentaApp(
                textfieldTotal.getText(),
                cantidad,
                textfieldFecha.getText(),
                cmbTipoPago.getValue(),
                textfieldDescripcion.getText(),
                productosMultiplicados,
                platillosMultiplicados
            );

            idTablaVentas.getItems().add(nuevaVentaApp);

            productosAgregados.addAll(nuevaVentaApp.getDetalleVentas());
            platillosAgregados.addAll(nuevaVentaApp.getDetallePlatillos());

           // mostrarAlerta(Alert.AlertType.INFORMATION, "Venta añadida", "Venta agregada exitosamente a la tabla.");
            limpiarCamposVenta();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Error de validación", e.getMessage());
        }
    }

    private boolean esFormularioInvalido() {
        return textfieldFecha.getText().isEmpty() || textfieldTotal.getText().isEmpty() ||
               cmbTipoPago.getValue() == null || textFieldProducto.getText().isEmpty();
    }

    /**
     * Configura el comportamiento de autocompletado para el campo de productos.
     * Permite buscar sugerencias basándose en el último fragmento después de una coma.
     * Utiliza debounce de 250ms para evitar congelamiento de la UI con catálogos grandes.
     */
    private void configurarAutoComplete() {
        textFieldProducto.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isBlank()) {
                contextMenu.hide();
                return;
            }
            pausa.setOnFinished(e -> ejecutarBusquedaProductos(newVal));
            pausa.playFromStart();
        });

        textFieldProducto.focusedProperty().addListener((obs, oldVal, isFocused) -> {
            if (!isFocused) contextMenu.hide();
        });
    }

    /**
     * Ejecuta la búsqueda de sugerencias de productos y platillos tras el debounce.
     * Filtra por el último fragmento después de una coma.
     */
    private void ejecutarBusquedaProductos(String texto) {
        String[] partes = texto.split(",");
        String ultimaParte = partes[partes.length - 1].trim();

        if (ultimaParte.isBlank()) {
            contextMenu.hide();
            return;
        }

        List<String> sugerenciasProductos = productosDisponibles.stream()
            .filter(p -> p.getTipoProducto() == TipoProducto.DIRECTO)
            .map(Producto::getNombre)
            .filter(p -> p.toLowerCase().contains(ultimaParte.toLowerCase()))
            .collect(Collectors.toList());

        List<String> sugerenciasPlatillos = platillosDisponibles.stream()
            .map(Platillo::getNombre)
            .filter(pl -> pl.toLowerCase().contains(ultimaParte.toLowerCase()))
            .collect(Collectors.toList());

        List<String> filtrados = new ArrayList<>(sugerenciasProductos);
        filtrados.addAll(sugerenciasPlatillos);

        if (filtrados.isEmpty()) {
            contextMenu.hide();
            return;
        }

        contextMenu.getItems().clear();
        for (String sugerencia : filtrados) {
            MenuItem item = new MenuItem(sugerencia);
            item.setOnAction(e -> {
                String textoActual = textFieldProducto.getText();
                int lastSep = textoActual.lastIndexOf(",");
                String prefijo = lastSep >= 0 ? textoActual.substring(0, lastSep + 1) + " " : "";
                textFieldProducto.setText(prefijo + sugerencia);
                textFieldProducto.positionCaret(textFieldProducto.getText().length());
                contextMenu.hide();
            });
            contextMenu.getItems().add(item);
        }
        contextMenu.show(textFieldProducto, Side.BOTTOM, 0, 0);
    }

    /**
     * Agrega un listener al campo de productos para calcular automáticamente el total
     * basándose en los precios de los productos y platillos ingresados.
     */
    private void configurarCalculoTotal() {
        var listener = (javafx.beans.value.ChangeListener<String>) (obs, oldVal, newVal) -> recalcularTotal();
        textFieldProducto.textProperty().addListener(listener);
        textfieldCantidad.textProperty().addListener(listener);
    }

    private void recalcularTotal() {
        try {
            double subtotal = ventaService.calcularTotal(textFieldProducto.getText(), productosDisponibles, platillosDisponibles);
            textfieldTotal.setText(String.valueOf((int) (subtotal * leerCantidad())));
        } catch (Exception e) {
            textfieldTotal.setText("0");
        }
    }

    private int leerCantidad() {
        try {
            int c = Integer.parseInt(textfieldCantidad.getText().trim());
            return c < 1 ? 1 : c;
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /**
     * Abre el diálogo de carga de ventas históricas, espera la selección de fecha
     * y carga las ventas correspondientes en la tabla de historial.
     */
    @FXML
    void cargarVentaAplicacion(ActionEvent event) {
        try {
            FXMLLoader loader1 = new FXMLLoader(getClass().getResource("/com/sistema/puntoventas/panelCargarVenta.fxml"));
            Parent root = loader1.load();
            CargarVentaController cargarController = loader1.getController();

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.getDialogPane().setContent(root);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.setTitle("Cargar Venta");

            Stage stage = (Stage) dialog.getDialogPane().getScene().getWindow();
            stage.showAndWait();

            String fechaElegida = cargarController.getFechaSeleccionada();
            if (fechaElegida != null && !fechaElegida.isEmpty()) {
                cargarVentasTableView(fechaElegida);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void cargarVentasTableView(String fecha) {
        List<ventaAplicacion> listaVentas = ventaService.obtenerVentasporFecha(fecha);
        if (listaVentas != null) {
            tablaHistorialVentas.setItems(FXCollections.observableArrayList(listaVentas));
        }
    }

    /**
     * Prepara el formulario para una nueva sesión de venta, limpiando la tabla
     * y las listas de seguimiento de productos y platillos.
     */
    @FXML
    void cargarNuevaVenta(ActionEvent event) {
        idTablaVentas.getItems().clear();
        // Limpiamos también el rastro manual al resetear la venta
        productosAgregados.clear();
        platillosAgregados.clear();
    }

    /**
     * Anula la venta seleccionada del historial tras verificar contraseña de administrador.
     * Restaura el stock y recarga la tabla de historial.
     */
    @FXML
    void anularVentaSeleccionada(ActionEvent event) {
        ventaAplicacion seleccionada = tablaHistorialVentas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            MensajesAlerta.mostrarMensaje("Anular Venta", "Seleccione una venta para anular.", Alert.AlertType.WARNING);
            return;
        }

        Dialog<ButtonType> passwordDialog = new Dialog<>();
        passwordDialog.setTitle("Anular Venta");
        passwordDialog.setHeaderText("Ingrese contraseña de administrador para anular la venta #" + seleccionada.getVenta().getIdVenta());

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Contraseña de administrador");
        passwordField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                passwordDialog.setResult(ButtonType.OK);
            }
        });

        passwordDialog.getDialogPane().setContent(passwordField);
        passwordDialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        passwordDialog.setResultConverter(btn -> btn == ButtonType.OK ? ButtonType.OK : null);

        Optional<ButtonType> resultado = passwordDialog.showAndWait();
        if (resultado.isEmpty() || resultado.get() != ButtonType.OK) return;

        String password = passwordField.getText();
        if (password == null || password.isBlank()) {
            MensajesAlerta.mostrarMensaje("Anular Venta", "La contraseña no puede estar vacía.", Alert.AlertType.WARNING);
            return;
        }

        if (!usuarioService.verificarContrasenaAdmin(password)) {
            MensajesAlerta.mostrarMensaje("Anular Venta", "Contraseña de administrador incorrecta.", Alert.AlertType.ERROR);
            return;
        }

        boolean exito = ventaService.anularVenta(seleccionada.getVenta().getIdVenta());
        if (exito) {
            MensajesAlerta.mostrarMensaje("Venta Anulada",
                "La venta #" + seleccionada.getVenta().getIdVenta() + " fue anulada y el stock restaurado.",
                Alert.AlertType.INFORMATION);
            String fecha = seleccionada.getVenta().getFechaHora().split(" ")[0];
            cargarVentasTableView(fecha);
        } else {
            MensajesAlerta.mostrarMensaje("Error", "No se pudo anular la venta.", Alert.AlertType.ERROR);
        }
    }

    /**
     * Elimina la venta seleccionada de la tabla temporal
     * y sincroniza las listas de seguimiento de productos y platillos.
     */
    @FXML
    void eliminarVenta(ActionEvent event) {
        ventaAplicacion seleccionada = idTablaVentas.getSelectionModel().getSelectedItem();
        if (seleccionada != null) {
            idTablaVentas.getItems().remove(seleccionada);

            // Sincronizamos las listas manuales eliminando lo que contenía esa fila
            productosAgregados.removeAll(seleccionada.getDetalleVentas());
            platillosAgregados.removeAll(seleccionada.getDetallePlatillos());
        } else {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida", "Seleccione un registro para eliminar.");
        }
    }

    /**
     * Persiste todas las ventas de la tabla en la base de datos en un hilo separado,
     * descuenta el stock de productos y platillos, y limpia las listas de seguimiento.
     */
    @FXML
    void guardarTablaEnBD(ActionEvent event) {
        if (idTablaVentas.getItems().isEmpty() || productosAgregados.isEmpty() && platillosAgregados.isEmpty()){
            mostrarAlerta(Alert.AlertType.WARNING, "Tabla vacía", "No hay datos para guardar.");
            return;
        }

        ArrayList<ventaAplicacion> tablaVentaAplicacion = new ArrayList<>(idTablaVentas.getItems());

        Service<Boolean> service = ventaTask.subirTablaBD(tablaVentaAplicacion);

        service.setOnSucceeded(e -> {
            if (service.getValue()) {
                System.out.println("[VENTA] Venta guardada en BD. Descontando stock de "
                                   + productosAgregados.size() + " productos y " + platillosAgregados.size() + " platillos.");
                ventaService.descontarProductoyPlatillo(productosAgregados, platillosAgregados);
                productosAgregados.clear();
                platillosAgregados.clear();
                idTablaVentas.getItems().clear();
                System.out.println("[VENTA] Stock actualizado con éxito.");
                mostrarAlerta(Alert.AlertType.INFORMATION, "Éxito", "Las ventas se han guardado correctamente.");
            }
        });

        service.setOnFailed(e -> {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo guardar la venta en la base de datos.");
        });

        service.start();
    }

    private void abrirDetalleVenta(ventaAplicacion ventaApp) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sistema/puntoventas/DetalleVenta.fxml"));
            Parent root = loader.load();

            DetalleVentaController controller = loader.getController();
            if (controller != null) {
                controller.cargarDetalle(ventaApp);
            }

            Stage stage = new Stage();
            stage.setTitle("Detalle de Venta");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.showAndWait();
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo abrir el detalle: " + e.getMessage());
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    private void limpiarCamposVenta() {
        textFieldProducto.clear();
        textfieldDescripcion.clear();
        cmbTipoPago.setValue("Efectivo");
        textfieldTotal.clear();
        textfieldCantidad.clear();
    }



     @FXML
    void recargarSugerenciaProductos(ActionEvent event) { //boton recargar sugerencias
        cargarCatalogos();

    }
}
