package com.sistema.puntoventas.controller.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.Categoria;
import com.sistema.puntoventas.modelo.moduloProducto.DetallePlatillo;
import com.sistema.puntoventas.modelo.moduloProducto.Platillo;
import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.modelo.moduloProducto.TipoProducto;
import com.sistema.puntoventas.service.PlatilloService;
import com.sistema.puntoventas.service.ProductoService;
import com.sistema.puntoventas.util.AlertaCamposVacios;
import com.sistema.puntoventas.util.FormatUtil;

import com.sistema.puntoventas.util.MensajesAlerta;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.event.ActionEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Controlador del formulario de registro/edición de platillos.
 * Permite definir nombre, precio, categoría y una lista temporal de ingredientes
 * con cantidades y unidades de medida.
 * Calcula el costo de producción en tiempo real al agregar ingredientes.
 */
public class PanelRegistroPlatillosController {

    @FXML
    private Button btnAgregarIngrediente;

    @FXML
    private Button btnRegistrarPlatillo;

    @FXML
    private ComboBox<Producto> cmbIngredientes;

    @FXML
    private CheckBox chkActivo;

    @FXML
    private ComboBox<Categoria> cmbCategoria;

    @FXML
    private TableColumn<DetallePlatillo, Integer> colId;

    @FXML
    private TableColumn<DetallePlatillo, String> colNombre;

    @FXML
    private TableColumn<DetallePlatillo, Double> colTipoProducto;

    @FXML
    private TableColumn<DetallePlatillo, Double> colCostoProduccion;

    @FXML
    private TableColumn<DetallePlatillo, String> colUnidadMedida;

    @FXML
    private Label lblEstado;

    @FXML
    private Label lblCostoTotal;

    @FXML
    private TableView<DetallePlatillo> tableProductos;

    @FXML
    private TextField txtCantidad;

    @FXML
    private TextField txtNombre;

    @FXML
    private TextField txtPrecio;

    @FXML
    private TextArea txtdescripcion;
    
    PlatilloService platilloService;
    ProductoService productoService;
    private Platillo platilloAEditar;

    private ObservableList<DetallePlatillo> listaIngredientesTemporal = FXCollections.observableArrayList();

    /**
     * Inicializa servicios, carga categorías e ingredientes en los combo boxes,
     * configura la tabla de ingredientes y asigna acciones a los botones.
     */
    public void initialize() throws Exception {


        AlertaCamposVacios.resaltarSiVacio(txtNombre,txtPrecio,txtCantidad);
        AlertaCamposVacios.configurarValidacionAutomatica(txtNombre,txtPrecio,txtCantidad);
        productoService = new ProductoService();
        platilloService = new PlatilloService();
        try {
            List<Categoria> categorias = productoService.obtenerCategorias();
            cmbCategoria.getItems().setAll(categorias);
            
            // Cargar productos para el ComboBox de ingredientes
            cmbIngredientes.getItems().setAll(platilloService.obtenerIngredientes());

            // Configurar el ComboBox para que muestre solo el nombre del ingrediente
            cmbIngredientes.setConverter(new javafx.util.StringConverter<Producto>() {
                @Override
                public String toString(Producto producto) {
                    return producto == null ? "" : producto.getNombre();
                }

                @Override
                public Producto fromString(String string) {
                    return null;
                }
            });

            configurarColumnasTabla();
            tableProductos.setItems(listaIngredientesTemporal);

        } catch (Exception e) {
            System.err.println("Error al cargar los datos: " + e.getMessage());
        }
        
        if (btnAgregarIngrediente != null) {
            btnAgregarIngrediente.setOnAction(this::agregarIngrediente);
        }

        if(btnRegistrarPlatillo != null){
            btnRegistrarPlatillo.setOnAction(this::registrarPlatillo);
        }
    }

    private void configurarColumnasTabla() {
        // Responsividad
        colNombre.prefWidthProperty().bind(tableProductos.widthProperty().multiply(0.40));
        colTipoProducto.prefWidthProperty().bind(tableProductos.widthProperty().multiply(0.20));
        colUnidadMedida.prefWidthProperty().bind(tableProductos.widthProperty().multiply(0.20));
        colCostoProduccion.prefWidthProperty().bind(tableProductos.widthProperty().multiply(0.20));

        // CellValueFactories
        colNombre.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getProducto().getNombre()));
        
        colTipoProducto.setCellValueFactory(cellData -> new SimpleDoubleProperty(cellData.getValue().getCantidadIngrediente()).asObject());
        colTipoProducto.setText("Cantidad");
        
        colUnidadMedida.setCellValueFactory(cellData -> {
            var unidad = cellData.getValue().getProducto().getUnidadMedida();
            return new SimpleStringProperty(unidad != null ? unidad.name() : "");
        });
        colUnidadMedida.setText("Unidad Medida");
        
        colCostoProduccion.setCellValueFactory(cellData -> {
            double costoIngrediente = platilloService.calcularCostoIngrediente(cellData.getValue());
            return new SimpleDoubleProperty(costoIngrediente).asObject();
        });
        colCostoProduccion.setText("Costo Ingrediente");
    }

    /**
     * Agrega el ingrediente seleccionado a la lista temporal tras validación de cantidad y stock.
     * Convierte la cantidad según la unidad de medida y actualiza el costo total.
     */
    @FXML
    public void agregarIngrediente(ActionEvent event) {
        Producto prodSeleccionado = cmbIngredientes.getValue();
        String cantidadStr = txtCantidad.getText().trim();
        
        if (prodSeleccionado == null || cantidadStr.isEmpty()) {
            mostrarError("Seleccione un ingrediente y digite la cantidad.");
            return;
        }
        
        try {
            double cantidad = Double.parseDouble(cantidadStr);
            if (cantidad <= 0) {
                mostrarError("La cantidad debe ser mayor a 0.");
                return;
            }
            
            double cantidadConvertida = platilloService.convertirCantidad(prodSeleccionado, cantidad);
            platilloService.validarStockIngredientes(prodSeleccionado, cantidadConvertida, listaIngredientesTemporal);
            
            DetallePlatillo detalle = new DetallePlatillo();
            detalle.setProducto(prodSeleccionado);
            detalle.setCantidadIngrediente(cantidadConvertida);
            
            listaIngredientesTemporal.add(detalle);
            actualizarCostoTotalEnPantalla();
            tableProductos.refresh();
            
            cmbIngredientes.getSelectionModel().clearSelection();
            txtCantidad.clear();
            mostrarInfo("Ingrediente agregado temporalmente.");
            
        } catch (NumberFormatException e) {
            mostrarError("Cantidad inválida.");
        } catch (Exception e) {
            mostrarError(e.getMessage());
            System.err.println("Error al agregar ingrediente: " + e.getMessage());
        }
    }

    /**
     * Registra un nuevo platillo con sus ingredientes, calcula el costo de producción
     * y lo envía al servicio para persistir en la base de datos.
     */
    @FXML
    public void registrarPlatillo(ActionEvent event) {
        try {
            // 1. Validaciones básicas
            if (txtNombre.getText().trim().isEmpty() || txtPrecio.getText().trim().isEmpty()) {
                //mostrarError("Nombre y precio son obligatorios.");
                MensajesAlerta.mostrarMensaje("Campos obligatorios", "Nombre y precio son obligatorios.", Alert.AlertType.WARNING);
                return;
            }

            double precio = Double.parseDouble(txtPrecio.getText().trim());
            if(precio <= 0){
               // mostrarError("Precio debe ser mayor a 0.");
                MensajesAlerta.mostrarMensaje("Precio inválido", "El precio debe ser mayor a 0.", Alert.AlertType.WARNING);
                return;
            }



            if (cmbCategoria.getValue() == null) {
                //mostrarError("Seleccione una categoría.");
                MensajesAlerta.mostrarMensaje("Categoría no seleccionada", "Seleccione una categoría.", Alert.AlertType.WARNING);
                return;
            }



            // 2. Construir el objeto PLATILLO
            Platillo nuevoPlatillo = new Platillo();
            nuevoPlatillo.setNombre(txtNombre.getText().trim());
            nuevoPlatillo.setPrecio(Double.parseDouble(txtPrecio.getText().trim()));
            nuevoPlatillo.setCategoria(cmbCategoria.getValue());

            // 3. Asignaciones automáticas por contexto
            nuevoPlatillo.setTipoProducto(TipoProducto.PLATILLO);
            nuevoPlatillo.setCostoProduccion(0.0); // El costo se calculará en base a los ingredientes
            nuevoPlatillo.setStockActual(0); // Los platillos no tienen stock, se preparan en el momento
            nuevoPlatillo.setEstado(true); // Activo por defecto

            // Asignar lista de ingredientes
            if (listaIngredientesTemporal.isEmpty()) {
                //mostrarError("El platillo debe tener al menos un ingrediente.");
                MensajesAlerta.mostrarMensaje("Sin ingredientes", "El platillo debe tener al menos un ingrediente.", Alert.AlertType.WARNING);
                return;
            }
            nuevoPlatillo.setIngrediente(new ArrayList<>(listaIngredientesTemporal));

            // Calcular y asignar el costo total de producción en el servicio antes de registrar
            platilloService.calcularCostoProduccion(nuevoPlatillo);

            // 4. Enviar al Service (Asumiendo que hiciste un PlatilloService)
            platilloService.registrarPlatillo(nuevoPlatillo);

            // 5. Mensaje de éxito y limpieza
            mostrarExito("Platillo registrado con éxito.");
            limpiarFormulario(); // Tu método de limpieza

            // (remove) cierre automatico del modal

        } catch (NumberFormatException e) {
            //mostrarError("El precio debe ser un número válido.");
            MensajesAlerta.mostrarMensaje("Error", "El precio debe ser un número válido.", Alert.AlertType.ERROR);

        } catch (Exception e) {
            //mostrarError(e.getMessage());
            MensajesAlerta.mostrarMensaje("Error al registrar platillo", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    /**
     * Actualiza un platillo existente con los datos del formulario.
     * Preserva el stockActual y fabricados del platillo original.
     */
    @FXML
    public void actualizarPlatillo(ActionEvent event) {
        try {
            if (platilloAEditar == null) {
                //mostrarError("No hay un platillo seleccionado para actualizar.");
                MensajesAlerta.mostrarMensaje("Platillo no seleccionado", "No hay un platillo seleccionado para actualizar.", Alert.AlertType.WARNING);
                return;
            }

            if (txtNombre.getText().trim().isEmpty() || txtPrecio.getText().trim().isEmpty()) {
                //mostrarError("Nombre y precio son obligatorios.");
                MensajesAlerta.mostrarMensaje("Campos incompletos", "Nombre y precio son obligatorios.", Alert.AlertType.WARNING);
                return;
            }

            if (cmbCategoria.getValue() == null) {
                mostrarError("Seleccione una categoría.");
                return;
            }

            Platillo platilloActualizado = new Platillo();
            platilloActualizado.setId(platilloAEditar.getId());
            platilloActualizado.setNombre(txtNombre.getText().trim());
            platilloActualizado.setPrecio(Double.parseDouble(txtPrecio.getText().trim()));
            platilloActualizado.setCategoria(cmbCategoria.getValue());
            platilloActualizado.setTipoProducto(TipoProducto.PLATILLO);
            platilloActualizado.setEstado(chkActivo.isSelected());
            platilloActualizado.setStockActual(platilloAEditar.getStockActual());
            platilloActualizado.setFabricados(platilloAEditar.getFabricados());

            if (!listaIngredientesTemporal.isEmpty()) {
                platilloActualizado.setIngrediente(new ArrayList<>(listaIngredientesTemporal));
            } else {
                platilloActualizado.setIngrediente(platilloAEditar.getIngrediente());
                platilloActualizado.setCostoProduccion(platilloAEditar.getCostoProduccion());
            }

            platilloService.actualizarPlatillo(platilloActualizado);

            //mostrarExito("Platillo actualizado con éxito.");
            MensajesAlerta.mostrarMensaje("Éxito", "Platillo actualizado con éxito.", Alert.AlertType.INFORMATION);

            // (remove) cierre automatico del modal

        } catch (NumberFormatException e) {
            //mostrarError("El precio debe ser un número válido.");
            MensajesAlerta.mostrarMensaje("Error", "El precio debe ser un número válido.", Alert.AlertType.ERROR);
        } catch (Exception e) {
            //mostrarError(e.getMessage());
            MensajesAlerta.mostrarMensaje("Error al actualizar platillo", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    /**
     * Carga los datos de un platillo existente en el formulario para modo edición.
     * Selecciona la categoría, carga los ingredientes y cambia el botón a "Actualizar Platillo".
     */
    public void cargarDatosParaEdicion(Platillo platillo) {
        this.platilloAEditar = platillo;
        if (platillo == null) {
            return;
        }

        txtNombre.setText(platillo.getNombre());
        txtPrecio.setText(String.valueOf(platillo.getPrecio()));
        if (platillo.getCategoria() != null) {
            for (Categoria categoria : cmbCategoria.getItems()) {
                if (categoria != null && categoria.getId() == platillo.getCategoria().getId()) {
                    cmbCategoria.getSelectionModel().select(categoria);
                    break;
                }
            }
        }

        listaIngredientesTemporal.clear();
        if (platillo.getIngrediente() != null && !platillo.getIngrediente().isEmpty()) {
            listaIngredientesTemporal.addAll(platillo.getIngrediente());
            actualizarCostoTotalEnPantalla();
            tableProductos.refresh();
        }

        btnRegistrarPlatillo.setText("Actualizar Platillo");
        btnRegistrarPlatillo.setOnAction(this::actualizarPlatillo);
        chkActivo.setSelected(platillo.isEstado());
        chkActivo.setVisible(true);
        chkActivo.setManaged(true);
    }


    private void actualizarCostoTotalEnPantalla() {
        try {
            Platillo platilloTemporal = new Platillo();
            platilloTemporal.setIngrediente(new ArrayList<>(listaIngredientesTemporal));

            // El service aplica toda la logica de calculo; el controller solo muestra.
            platilloService.calcularCostoProduccion(platilloTemporal);
            double costoTotal = platilloTemporal.getCostoProduccion();

            if (lblCostoTotal != null) {
                lblCostoTotal.setText("Costo Produccion: $ " + FormatUtil.formatoMoneda(costoTotal));
            }
        } catch (Exception e) {
            if (lblCostoTotal != null) {
                lblCostoTotal.setText("Costo Produccion: $ 0");
            }
        }
    }

    private void limpiarFormulario() {
        txtNombre.clear();
        txtPrecio.clear();
        txtdescripcion.clear();
        cmbCategoria.getSelectionModel().clearSelection();
        cmbIngredientes.getSelectionModel().clearSelection();
        txtCantidad.clear();
        listaIngredientesTemporal.clear();
        tableProductos.refresh();
        actualizarCostoTotalEnPantalla();
        chkActivo.setSelected(true);
        chkActivo.setVisible(false);
        chkActivo.setManaged(false);
    }

    private void mostrarError(String mensaje) {
        lblEstado.getStyleClass().removeAll("status", "status-success", "status-info");
        lblEstado.getStyleClass().add("status-error");
        lblEstado.setText(mensaje);
    }

    private void mostrarExito(String mensaje) {
        lblEstado.getStyleClass().removeAll("status", "status-error", "status-info");
        lblEstado.getStyleClass().add("status-success");
        lblEstado.setText(mensaje);
    }

    private void mostrarInfo(String mensaje) {
        lblEstado.getStyleClass().removeAll("status", "status-error", "status-success");
        lblEstado.getStyleClass().add("status-info");
        lblEstado.setText(mensaje);
    }

}
