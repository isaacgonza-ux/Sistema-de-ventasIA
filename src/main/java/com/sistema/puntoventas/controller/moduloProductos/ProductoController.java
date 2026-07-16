package com.sistema.puntoventas.controller.moduloProductos;

import com.sistema.puntoventas.modelo.moduloProducto.Categoria;
import com.sistema.puntoventas.modelo.moduloProducto.Producto;
import com.sistema.puntoventas.modelo.moduloProducto.TipoProducto;
import com.sistema.puntoventas.modelo.moduloProducto.UnidadMedida;
import com.sistema.puntoventas.service.ProductoService;
import com.sistema.puntoventas.util.AlertaCamposVacios;
import com.sistema.puntoventas.util.MensajesAlerta;
import javafx.fxml.FXML;
import javafx.event.ActionEvent;

import javafx.scene.control.*;
import javafx.util.StringConverter;

import java.util.List;

import static com.sistema.puntoventas.util.MensajesAlerta.mostrarMensaje;

/**
 * Controlador del formulario de registro/edición de productos.
 * Valida campos obligatorios, precios, stocks y unidades de medida.
 * Implementa protección de margen (precio venta mínimo 10% mayor al compra)
 * y deshabilita dinámicamente campos según el tipo de producto y unidad de medida.
 */
public class ProductoController {




        @FXML
        private Button btnRegistrar;

        @FXML
        private CheckBox chkActivo;

        @FXML
        private Label lblEstado;

        @FXML
        private ComboBox<Categoria> cmbCategoria;

        @FXML
        private TextField txtFechaVenc;

       /* @FXML
        private TextField txtImagen;*/

        @FXML
        private TextField txtNombre;

        @FXML
        private TextField txtPrecioCompra;

        @FXML
        private TextField txtPrecioVenta;

        @FXML
        private TextField txtStockActual;

        @FXML
        private TextField txtStockMinimo;

        @FXML
        private ComboBox<UnidadMedida> cmbUnidadMedida;

        @FXML
        private TextField txtCantidad;

        @FXML
        private ComboBox<TipoProducto> cmbTipoProducto;


        private ProductoService productoService;
        private Producto productoAEditar = null;







    /**
     * Inicializa la validación de campos, carga categorías y configura los combo boxes
     * de unidad de medida, tipo de producto y categoría con listeners dinámicos
     * que habilitan/deshabilitan campos según la selección.
     */
    @FXML
    public void initialize() throws Exception {
            AlertaCamposVacios.resaltarSiVacio(txtNombre, txtPrecioCompra,txtStockActual,txtStockMinimo);
            AlertaCamposVacios.configurarValidacionAutomatica(txtNombre, txtPrecioCompra,txtStockActual,txtStockMinimo);

            cmbTipoProducto.valueProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue == TipoProducto.DIRECTO) { //si es directo resaltar en rojo el textfield precio
                    AlertaCamposVacios.resaltarSiVacio(txtPrecioVenta);
                    AlertaCamposVacios.configurarValidacionAutomatica(txtPrecioVenta);
                }
            });

            cmbUnidadMedida.valueProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue != UnidadMedida.UNIDAD) { 
                    AlertaCamposVacios.resaltarSiVacio(txtCantidad);
                    AlertaCamposVacios.configurarValidacionAutomatica(txtCantidad);
                }
            });



            productoService = new ProductoService();
            cmbUnidadMedida.getItems().setAll(UnidadMedida.values());
            cmbTipoProducto.getItems().setAll(

                    TipoProducto.DIRECTO,
                    TipoProducto.SOLO_INVENTARIO
            );

            try {
                List<Categoria>categorias = productoService.obtenerCategorias();
                cmbCategoria.getItems().setAll(categorias);
                if (!cmbCategoria.getItems().isEmpty()) {
                    cmbCategoria.getSelectionModel().selectFirst();
                }
            }catch (Exception e){
                MensajesAlerta.mostrarMensaje("Aviso ","No hay categorias, se recomienda agregar una", Alert.AlertType.INFORMATION);
            }

            cmbUnidadMedida.setConverter(new StringConverter<>() {
                @Override
                public String toString(UnidadMedida unidadMedida) {
                    return formatearUnidadMedida(unidadMedida);
                }

                @Override
                public UnidadMedida fromString(String string) {
                    return null;
                }
            });
            cmbUnidadMedida.setButtonCell(new ListCell<>() {
                @Override
                protected void updateItem(UnidadMedida item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? null : formatearUnidadMedida(item));
                }
            });
            cmbUnidadMedida.setCellFactory(listView -> new ListCell<>() {
                @Override
                protected void updateItem(UnidadMedida item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? null : formatearUnidadMedida(item));
                }
            });

            cmbUnidadMedida.getSelectionModel().selectedItemProperty().addListener((observable, valorViejo, valorNuevo) -> {
                if (valorNuevo != null) {

                    switch (valorNuevo) {

                        case UNIDAD:
                            txtCantidad.setText("1");
                            txtCantidad.setDisable(true); // Bloqueamos el campo para el usuario
                            break;


                        case GRAMOS:
                        case MILILITROS:
                            txtCantidad.clear();
                            txtCantidad.setDisable(false); // Habilitamos el campo
                            break;

                        // Si tienes más opciones, agrégalas aquí...
                    }
                }
            });

                cmbTipoProducto.setConverter(new StringConverter<>() {
                    @Override
                    public String toString(TipoProducto tipoProducto) {
                        return formatearTipoProducto(tipoProducto);
                    }

                    @Override
                    public TipoProducto fromString(String string) {
                        return null;
                    }
                });

                cmbTipoProducto.getSelectionModel().selectedItemProperty().addListener((observable, valorViejo, valorNuevo) ->{
                    if(valorNuevo != null){
                        switch (valorNuevo){
                            case SOLO_INVENTARIO:
                                txtPrecioVenta.setText("0");
                                txtPrecioVenta.setDisable(true);
                                System.out.println("Campo precio venta bloqueado");
                                break;

                            case PLATILLO:
                            case DIRECTO:
                                txtPrecioVenta.clear();
                                txtPrecioVenta.setDisable(false);
                                System.out.println("Campo precio venta desbloqueado");
                                break;
                        }
                        
                    }
                });

                cmbCategoria.setConverter(new StringConverter<Categoria>() {
                    @Override
                    public String toString(Categoria categoria) {
                        return categoria != null ? categoria.getNombreCategoria() : "";
                    }

                    @Override
                    public Categoria fromString(String string) {
                        return null;
                    }
                });



        }

    /**
     * Registra un nuevo producto o actualiza uno existente según el modo actual.
     * Valida nombre único, precios, stocks, unidad de medida y tipo de producto.
     * Aplica protección de margen para productos de tipo DIRECTO.
     */
    @FXML
   public  void registrarProducto(ActionEvent event) {
            try{

                String nombreIngresado = txtNombre.getText().trim().toLowerCase();



                if(nombreIngresado.isEmpty()){
                    mostrarError("El nombre del producto no puede estar vacío.");
                    return;
                }



                // Si estamos editando, ignoramos su propio ID. Si es nuevo, pasamos 0.
                int idAExcluir = (productoAEditar != null) ? productoAEditar.getId() : 0;

                if (productoService.existeNombre(nombreIngresado, idAExcluir)) {
                    mostrarError("Ya existe otro producto con ese nombre.");
                    return;
                }

                if(cmbUnidadMedida.getValue() == null){
                    mostrarError("Seleccione una unidad de medida.");
                    return;
                }

                if(cmbTipoProducto.getValue() == null){
                    mostrarError("Seleccione un tipo de producto.");
                    return;
                }

                if (txtPrecioCompra.getText().trim().isEmpty() ||
                        txtStockActual.getText().trim().isEmpty() ||
                        txtStockMinimo.getText().trim().isEmpty() ||
                        txtCantidad.getText().trim().isEmpty()) {

                    mostrarError("Los precios, stocks y cantidad son obligatorios.");
                    return;
                }


                double precioCompra = Double.parseDouble(txtPrecioCompra.getText());
                double precioVenta = Double.parseDouble(txtPrecioVenta.getText().isEmpty() ? "0" : txtPrecioVenta.getText());
                int stockActual = Integer.parseInt(txtStockActual.getText());
                int stockMinimo = Integer.parseInt(txtStockMinimo.getText());


                if(precioCompra <=0){
                    mostrarError("El precio de compra debe ser mayor a 0.");
                    return;
                }

                if (cmbTipoProducto.getValue() == TipoProducto.SOLO_INVENTARIO) {
                    precioVenta = 0.0;
                }



                if (cmbTipoProducto.getValue() != TipoProducto.SOLO_INVENTARIO) {
                    double precioMinimoVenta = precioCompra * 1.10; // Costo + 10% mínimo

                    if (precioVenta < precioMinimoVenta) {
                        mostrarError("Precio venta debe ser ≥10% mayor al precio de compra.");
                        return;
                    }
                }


                if(stockActual <=0 ){
                    mostrarError("El stock actual debe ser mayor a 0.");
                    return;
                }

                if(stockMinimo <=0){
                    mostrarError("El stock mínimo debe ser mayor a 0.");
                    return;
                }



                if(productoAEditar == null) {

                    Producto nuevoProducto = new Producto();
                    nuevoProducto.setNombre(nombreIngresado);
                    nuevoProducto.setPrecioCompra(precioCompra);
                    nuevoProducto.setPrecioVenta(precioVenta);
                    nuevoProducto.setStockActual(stockActual);
                    nuevoProducto.setStockMinimo(stockMinimo);
                    nuevoProducto.setCategoria(cmbCategoria.getValue());
                    nuevoProducto.setFechaVenc(txtFechaVenc.getText());
                    nuevoProducto.setActivo(true);
                    nuevoProducto.setUnidadMedida(cmbUnidadMedida.getValue());
                    nuevoProducto.setCantidad(Double.parseDouble(txtCantidad.getText()));
                    nuevoProducto.setTipoProducto(cmbTipoProducto.getValue());
                    lblEstado.setText("");
                    lblEstado.getStyleClass().removeAll("status-error", "status-success", "status-info");

                try{
                    //lo enviamos al service para hacer validaciones necesarias
                    productoService.registrarProducto(nuevoProducto);
                    System.err.println("Producto registrado: " + nuevoProducto.getNombre());
                    mostrarExito("Producto registrado con éxito.");
                    limpiarFormulario();
                } catch (RuntimeException e) {
                    System.err.println("Advertencia: El producto se guardó, pero falló el historial: " + e.getMessage());
                    mostrarExito("Producto registrado (sin historial).");
                    limpiarFormulario();
                }
                }else {
                    productoAEditar.setNombre(nombreIngresado);
                    productoAEditar.setPrecioCompra(precioCompra);
                    productoAEditar.setPrecioVenta(precioVenta);
                    productoAEditar.setStockActual(stockActual);
                    productoAEditar.setStockMinimo(stockMinimo);
                    productoAEditar.setCategoria(cmbCategoria.getValue());
                    productoAEditar.setFechaVenc(txtFechaVenc.getText());
                   // productoAEditar.setImagen(txtImagen.getText());
                    productoAEditar.setUnidadMedida(cmbUnidadMedida.getValue());
                    productoAEditar.setCantidad(Double.parseDouble(txtCantidad.getText()));
                    productoAEditar.setTipoProducto(cmbTipoProducto.getValue());
                    productoAEditar.setActivo(chkActivo.isSelected());


                    productoService.actualizarProducto(productoAEditar); // Llama al UPDATE
                    mostrarExito("Producto actualizado con éxito.");
                    limpiarFormulario();
                    productoAEditar = null;
                    chkActivo.setVisible(false);
                    chkActivo.setManaged(false);
                }

            } catch (NumberFormatException e) {
                mostrarError("Precios y stock deben ser números válidos.");
            } catch (Exception e) {
                mostrarError(e.getMessage());
            }

        }

    /**
     * Carga los datos de un producto existente en el formulario para modo edición.
     * Cambia el texto del botón a "Actualizar Producto".
     */
    public void ActualizarProducto(Producto producto) {
        this.productoAEditar = producto;

        cmbCategoria.setValue(producto.getCategoria());
        cmbUnidadMedida.setValue(producto.getUnidadMedida());
        cmbTipoProducto.setValue(producto.getTipoProducto());
        txtCantidad.setText(String.valueOf(producto.getCantidad()));

        txtNombre.setText(producto.getNombre());
        txtPrecioCompra.setText(String.valueOf(producto.getPrecioCompra()));
        txtPrecioVenta.setText(String.valueOf(producto.getPrecioVenta()));
        txtStockActual.setDisable(true);
        txtStockActual.setText(String.valueOf(producto.getStockActual()));
        txtStockMinimo.setText(String.valueOf(producto.getStockMinimo()));
        txtFechaVenc.setText(producto.getFechaVenc());
       // txtImagen.setText(producto.getImagen());
        chkActivo.setSelected(producto.getActivo() != null && producto.getActivo());
        chkActivo.setVisible(true);
        chkActivo.setManaged(true);

        btnRegistrar.setText("Actualizar Producto");
    }

    private void limpiarFormulario() {
        txtNombre.clear();
        txtPrecioCompra.clear();
        txtPrecioVenta.clear();
        cmbCategoria.getSelectionModel().clearSelection();
        txtFechaVenc.clear();
        txtStockActual.clear();
        txtStockMinimo.clear();
        //txtImagen.clear();
        cmbUnidadMedida.getSelectionModel().clearSelection();
        cmbTipoProducto.getSelectionModel().clearSelection();
        txtCantidad.clear();
        chkActivo.setSelected(true);
        chkActivo.setVisible(false);
        chkActivo.setManaged(false);
    }




    private String formatearUnidadMedida(UnidadMedida unidadMedida) {
        if (unidadMedida == null) {
            return "";
        }

        String texto = unidadMedida.name().toLowerCase();
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    private String formatearTipoProducto(TipoProducto tipoProducto){
            if(tipoProducto == null){
                return "";
            }

            String texto = tipoProducto.name().toLowerCase();
            return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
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

}
