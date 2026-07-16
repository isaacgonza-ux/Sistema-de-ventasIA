package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.modelo.ventaAplicacion;
import com.sistema.puntoventas.service.ProductoService;
import com.sistema.puntoventas.service.UsuarioService;
import com.sistema.puntoventas.service.VentaService;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.input.MouseEvent;

import java.util.List;

/**
 * Controlador del dashboard principal.
 * Muestra métricas resumen (total usuarios, productos, ventas) y tarjetas de navegación
 * que permiten acceder rápidamente a cada módulo del sistema.
 */
public class DashboardVistaController {

    @FXML private Label lblTotalCompras;
    @FXML private Label lblTotalProductos;
    @FXML private Label lblTotalUsuarios;
    @FXML private StackPane contentArea;

    private PanelPrincipalVistaController parentController;
    private UsuarioService usuarioService;
    private ProductoService productoService;
    private VentaService ventaService;

    /**
     * Inicializa los servicios y carga las métricas del dashboard.
     */
    @FXML
    public void initialize() {
        usuarioService = new UsuarioService();
        productoService = new ProductoService();
        ventaService = new VentaService();
        cargarMetricas();
    }

    public void setParentController(PanelPrincipalVistaController parent) {
        this.parentController = parent;
    }

    private void cargarMetricas() {
        try {
            // Usuarios
            int totalUsuarios = usuarioService.obtenerUsuarios().size();
            lblTotalUsuarios.setText(String.valueOf(totalUsuarios));

            // Productos
            int totalProductos = productoService.obtenerProductos().size();
            lblTotalProductos.setText(String.valueOf(totalProductos));

            // Ventas
            List<ventaAplicacion> ventas = ventaService.traerTodasLasVentas();
            lblTotalCompras.setText(String.valueOf(ventas != null ? ventas.size() : 0));

        } catch (Exception e) {
            System.err.println("Error al cargar métricas: " + e.getMessage());
        }
    }

    // --- MÉTODOS PARA CAMBIAR DE VISTA (TARJETAS) ---

    /**
     * Recarga las métricas del dashboard al hacer clic en la tarjeta de Dashboard.
     */
    @FXML
    public void abrirModuloDashboard(MouseEvent event) {
        cargarMetricas();
    }

    /**
     * Navega al módulo de usuarios.
     */
    @FXML
    public void abrirModuloUsuarios(MouseEvent event) {
        cargarVista("/com/sistema/puntoventas/PanelPrincipalUsuarios.fxml");
    }

    /**
     * Navega al módulo de productos.
     */
    @FXML
    public void abrirModuloProductos(MouseEvent event) {
        // CORREGIDO: Se cambió a PanelInventario.fxml que es tu archivo real
        cargarVista("/com/sistema/puntoventas/PanelPrincipalProductos.fxml");
    }

    /**
     * Navega al módulo de ventas/órdenes.
     */
    @FXML
    public void abrirModuloOrdenes(MouseEvent event) {
        cargarVista("/com/sistema/puntoventas/panelVentas.fxml");
    }

    /**
     * Navega al módulo de categorías.
     */
    @FXML
    public void abrirModuloCategorias(MouseEvent event) {
        cargarVista("/com/sistema/puntoventas/PanelPrincipalCategorias.fxml");
    }

    /**
     * Navega al módulo de reportes/estadísticas.
     */
    @FXML
    public void abrirModuloReportes(MouseEvent event) {
        cargarVista("/com/sistema/puntoventas/PanelPrincipalEstadisticasVista.fxml");
    }

    /**
     * Navega al módulo de perfil (redirige a usuarios temporalmente).
     */
    @FXML
    public void abrirModuloPerfil(MouseEvent event) {
        // Si no tienes FXML de perfil aún, cargará el de usuarios temporalmente
        cargarVista("/com/sistema/puntoventas/PanelPrincipalUsuarios.fxml");
    }

    /**
     * Navega al módulo de tienda/inventario.
     */
    @FXML
    public void abrirModuloTienda(MouseEvent event) {
        // Si no tienes FXML de tienda aún, cargará el de usuarios temporalmente
        cargarVista("/com/sistema/puntoventas/PanelInventario.fxml");
    }

    // --- MÉTODO PRINCIPAL PARA CARGAR LOS FXML ---
    private void cargarVista(String fxmlPath) {
        if (parentController != null) {
            String archivo = fxmlPath.replace("/com/sistema/puntoventas/", "");
            parentController.navegarA(archivo);
        }
    }
}