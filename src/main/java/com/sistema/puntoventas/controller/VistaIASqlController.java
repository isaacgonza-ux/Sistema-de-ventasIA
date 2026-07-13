package com.sistema.puntoventas.controller;

import com.sistema.puntoventas.repository.IConsultaSQLRepository;
import com.sistema.puntoventas.repository.ILLMRepository;
import com.sistema.puntoventas.repository.impl.ConsultaSQLRepositoryImpl;
import com.sistema.puntoventas.repository.impl.LLMRepositoryImpl;
import com.sistema.puntoventas.modelo.ResultadoConsulta;
import com.sistema.puntoventas.service.IASqlService;
import com.sistema.puntoventas.util.EncriptadorApiKey;
import com.sistema.puntoventas.util.ExportadorCSV;
import com.sistema.puntoventas.util.MensajesAlerta;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.net.URL;
import java.util.*;

/**
 * Controlador de la vista de IA SQL (Natural Language to SQL).
 * Permite consultar la base de datos en lenguaje natural usando Gemini o Qwen local,
 * muestra resultados en tabla dinámica y permite exportar a CSV.
 * Gestiona la configuración de API Key de Gemini con encriptación.
 */
public class VistaIASqlController implements Initializable {

    @FXML
    private TextField txtPrompt;

    @FXML
    private ChoiceBox<String> cmbModo;

    @FXML
    private Button btnEjecutar;

    @FXML
    private Button btnConfigKey;

    @FXML
    private Button btnReporte;

    @FXML
    private Label lblEstadoApi;

    @FXML
    private Label lblSqlGenerado;

    @FXML
    private TableView<ObservableList<String>> tableResultados;

    @FXML
    private List<Map<String, String>> DatosConsultados = new ArrayList();


    private IASqlService iaSqlService;
    private ILLMRepository llmRepository;
    private IConsultaSQLRepository consultaRepository;

    /**
     * Inicializa el servicio de IA SQL, configura el choice box de modo (Gemini por defecto),
     * asigna acciones a los botones y establece el placeholder de la tabla de resultados.
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        this.llmRepository = new LLMRepositoryImpl();
        this.consultaRepository = new ConsultaSQLRepositoryImpl();
        this.iaSqlService = new IASqlService(llmRepository, consultaRepository);

        cmbModo.getItems().addAll("Gemini", "Local (Qwen2.5-3B)");
        cmbModo.setValue("Gemini");
        cmbModo.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> actualizarEstadoModo());

        actualizarEstadoModo();
        limpiarSqlLabel();

        tableResultados.setPlaceholder(new Label("Escribe una consulta y presiona \"Consultar\" para ver los resultados."));

        txtPrompt.setOnAction(e -> ejecutarConsulta());
        btnEjecutar.setOnAction(e -> ejecutarConsulta());
        btnConfigKey.setOnAction(e -> configurarApiKey());
        btnReporte.setOnAction(e -> exportarReporte());
        btnReporte.setDisable(true);
    }

        private void actualizarEstadoModo() {
            boolean isGemini = "Gemini".equals(cmbModo.getValue());
            btnConfigKey.setVisible(isGemini);
            if (isGemini) {
                try {

                    String keyEncriptada = llmRepository.obtenerApiKey();

                    if (keyEncriptada != null && !keyEncriptada.isBlank()) {

                        lblEstadoApi.setText("Gemini - API Key configurada ");
                        lblEstadoApi.setStyle("-fx-background-color: #d1fae5; -fx-text-fill: #065f46; -fx-padding: 5; -fx-background-radius: 4;");
                    } else {
                        lblEstadoApi.setText("Gemini - API Key no configurada ");
                        lblEstadoApi.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #991b1b; -fx-padding: 5; -fx-background-radius: 4;");
                    }
                } catch (Exception e) {
                    System.err.println("Error al validar el estado de la API Key en la interfaz: " + e.getMessage());
                    lblEstadoApi.setText("Gemini - Error al leer clave");
                    lblEstadoApi.setStyle("-fx-background-color: #ffedd5; -fx-text-fill: #9a3412; -fx-padding: 5; -fx-background-radius: 4;");
                }
            } else {
                lblEstadoApi.setText("Modo Local - Qwen2.5-3B (CPU)");
                lblEstadoApi.setStyle("-fx-background-color: #dbeafe; -fx-text-fill: #1e40af; -fx-padding: 5; -fx-background-radius: 4;");
            }
        }

    private void limpiarSqlLabel() {
        lblSqlGenerado.setVisible(false);
        lblSqlGenerado.setManaged(false);
        lblSqlGenerado.setText("");
    }

    private void mostrarSqlLabel(String sql) {
        lblSqlGenerado.setText("SQL generado: " + sql);
        lblSqlGenerado.setStyle("-fx-background-color: #dbeafe; -fx-text-fill: #1e40af; -fx-font-family: monospace;");
        lblSqlGenerado.setVisible(true);
        lblSqlGenerado.setManaged(true);
    }

    /**
     * Abre un diálogo para configurar la API Key de Gemini.
     * Permite ingresar, eliminar o actualizar la clave encriptada.
     */
    private void configurarApiKey() {
        String keyActual = llmRepository.obtenerApiKey();
        String keyLegible = "";

        try {
            if (keyActual != null && !keyActual.isBlank()) {
                keyLegible = EncriptadorApiKey.desencriptar(keyActual);
            }
        } catch (Exception e) {
            System.err.println("No se pudo desencriptar la clave actual para el diálogo: " + e.getMessage());
            // Si falla (por ejemplo, porque era una clave vieja sin encriptar), mostramos el texto tal cual
            keyLegible = keyActual;
        }
        TextInputDialog dialog = new TextInputDialog(keyLegible != null ? keyLegible : "");
        dialog.setTitle("Configurar API Key");
        dialog.setHeaderText("API Key de Gemini");
        dialog.setContentText("Ingresa tu API Key de Google Gemini:");

        ButtonType btnEliminar = new ButtonType("Eliminar");
        dialog.getDialogPane().getButtonTypes().add(btnEliminar);

        dialog.setResultConverter(btn -> {
            if (btn == btnEliminar) {
                return "";
            }
            return dialog.getEditor().getText();
        });

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            String valor = result.get().trim();
            try {
                if (valor.isEmpty()) {
                    llmRepository.eliminarApiKey();
                } else {
                    String encriptarApiKey = EncriptadorApiKey.encriptar(valor);
                    llmRepository.guardarApiKey(encriptarApiKey);
                }
                actualizarEstadoModo();
            } catch (Exception e) {
                System.out.println("Error al guardar la API Key: " + e.getMessage());
                MensajesAlerta.mostrarMensaje("Error al guardar la API Key: ", "Intente de nuevo", Alert.AlertType.ERROR);
            }
        }
    }

    /**
     * Ejecuta la consulta en lenguaje natural en un hilo background,
     * genera columnas dinámicas con los resultados y muestra el SQL generado.
     * Deshabilita el botón durante la consulta y habilita el botón de reporte si hay datos.
     */
    @FXML
    private void ejecutarConsulta() {
        String consulta = txtPrompt.getText().trim();
        if (consulta.isEmpty()) {
            return;
        }

        boolean isGemini = "Gemini".equals(cmbModo.getValue());

        if (isGemini) {
            String key = llmRepository.obtenerApiKey();
            if (key == null || key.isBlank()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("API Key requerida");
                alert.setHeaderText(null);
                alert.setContentText("Debes configurar una API Key de Gemini antes de consultar. Haz clic en ⚙️.");
                alert.showAndWait();
                return;
            }
        }

        Platform.runLater(() -> {
            btnEjecutar.setDisable(true);
            btnEjecutar.setText("Consultando...");
        });

        String modo = isGemini ? "gemini" : "local";

        javafx.concurrent.Task<ResultadoConsulta> task = new javafx.concurrent.Task<>() {
            @Override
            protected ResultadoConsulta call() throws Exception {
                return iaSqlService.ejecutarConsultaNatural(consulta, modo);
            }
        };

        task.setOnSucceeded(evt -> {
            ResultadoConsulta resultado = task.getValue();
            this.DatosConsultados.clear();
            if (resultado == null || resultado.getColumnas().isEmpty()) {
                tableResultados.getColumns().clear();
                tableResultados.getItems().clear();
                tableResultados.setPlaceholder(new Label("No se encontraron resultados para tu consulta."));
                btnReporte.setDisable(true);
            } else {
                generarColumnasDinamicas(resultado.getColumnas());
                cargarFilas(resultado.getColumnas().size(), resultado.getFilas());
                autoAjustarColumnas(tableResultados);

                List<String> columnas = resultado.getColumnas();
                List<List<String>> filas = resultado.getFilas();

                if (filas != null) {
                    for (List<String> fila : filas) {
                        Map<String, String> mapaFila = new java.util.LinkedHashMap<>();
                        for (int i = 0; i < columnas.size(); i++) {
                            // Si por seguridad una fila es más corta que las columnas, evitamos un desbordamiento
                            String valor = (i < fila.size()) ? fila.get(i) : "";
                            mapaFila.put(columnas.get(i), valor);
                        }
                        this.DatosConsultados.add(mapaFila);
                    }
                }

                btnReporte.setDisable(false);
            }
            String sqlGen = resultado.getSqlGenerado();
            if (sqlGen != null && !sqlGen.isBlank()) {
                mostrarSqlLabel(sqlGen);
            } else {
                limpiarSqlLabel();
            }
            btnEjecutar.setDisable(false);
            btnEjecutar.setText("Consultar");
        });

        task.setOnFailed(evt -> {
            Throwable ex = task.getException();
            String msg = (ex != null ? ex.getMessage() : "Error desconocido");
            System.err.println("Error al ejecutar consulta: " + msg);

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText(msg);
            alert.showAndWait();

            tableResultados.getColumns().clear();
            tableResultados.getItems().clear();
            tableResultados.setPlaceholder(new Label("Error al ejecutar la consulta."));
            limpiarSqlLabel();
            btnEjecutar.setDisable(false);
            btnEjecutar.setText("Consultar");
        });

        Thread th = new Thread(task, "IASql-Worker");
        th.setDaemon(true);
        th.start();
    }

    private void generarColumnasDinamicas(List<String> nombresColumnas) {
        tableResultados.getColumns().clear();

        for (int i = 0; i < nombresColumnas.size(); i++) {
            final int colIndex = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(nombresColumnas.get(i));
            col.setCellValueFactory(data -> {
                if (colIndex < data.getValue().size()) {
                    return new ReadOnlyStringWrapper(data.getValue().get(colIndex));
                }
                return new ReadOnlyStringWrapper("");
            });
            col.setCellFactory(tc -> new TableCell<>() {
                @Override
                protected void updateItem(String value, boolean empty) {
                    super.updateItem(value, empty);
                    setText((empty || value == null) ? null : value);
                }
            });
            tableResultados.getColumns().add(col);
        }
    }

    private void cargarFilas(int numColumnas, List<List<String>> filas) {
        ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
        for (List<String> fila : filas) {
            ObservableList<String> row = FXCollections.observableArrayList();
            for (int i = 0; i < numColumnas; i++) {
                row.add(i < fila.size() ? fila.get(i) : "");
            }
            data.add(row);
        }
        tableResultados.setItems(data);
    }

    private void autoAjustarColumnas(TableView<?> table) {
        for (TableColumn<?, ?> col : table.getColumns()) {
            col.setPrefWidth(calcularAnchoOptimo(col));
        }
    }

    private double calcularAnchoOptimo(TableColumn<?, ?> col) {
        double ancho = 0;

        Text text = new Text(col.getText());
        text.setFont(Font.font("System", FontWeight.BOLD, 13));
        ancho = text.getLayoutBounds().getWidth() + 25;

        for (int i = 0; i < Math.min(col.getTableView().getItems().size(), 100); i++) {
            Object cellData = col.getCellData(i);
            if (cellData != null) {
                text = new Text(cellData.toString());
                text.setFont(Font.font("System", 13));
                double w = text.getLayoutBounds().getWidth() + 25;
                if (w > ancho) {
                    ancho = w;
                }
            }
        }

        return Math.min(ancho, 400);
    }


    /**
     * Exporta los resultados de la consulta a un archivo CSV usando el ExportadorCSV.
     */
    private void exportarReporte(){
        if(DatosConsultados == null || DatosConsultados.isEmpty()) return;

        Stage stageActual = (Stage) btnReporte.getScene().getWindow();

         boolean exito = ExportadorCSV.exportarResultadosIA(DatosConsultados, stageActual);

         if(exito){
             MensajesAlerta.mostrarMensaje("Reporte exportado exitosamente", "El archivo CSV se ha generado correctamente.", Alert.AlertType.INFORMATION);
         }else{
             MensajesAlerta.mostrarMensaje("Error al exportar reporte", "Ocurrió un error al generar el archivo CSV.", Alert.AlertType.ERROR);
         }

    }
}
