package com.sistema.puntoventas.service;

import com.sistema.puntoventas.modelo.ResultadoConsulta;
import com.sistema.puntoventas.repository.IConsultaSQLRepository;
import com.sistema.puntoventas.repository.ILLMRepository;
import com.sistema.puntoventas.repository.impl.ConsultaSQLRepositoryImpl;
import com.sistema.puntoventas.repository.impl.LLMRepositoryImpl;
import com.sistema.puntoventas.util.IAManager;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.io.File;
import com.sistema.puntoventas.util.EncriptadorApiKey;
import com.sistema.puntoventas.controller.LoginController;

/**
 * Servicio de consulta SQL natural mediante inteligencia artificial.
 * <p>
 * Convierte preguntas en lenguaje natural a consultas SQL seguras utilizando
/// Gemini (cloud) o Qwen2.5-3B (local). Valida que las consultas sean solo SELECT
/// y bloquea acceso a tablas sensibles. Registra cada consulta en auditoría.
 * </p>
 */
public class IASqlService {

    private static final String RUTA_IA_SQL = IAManager.getIaSqlDir();
    private static final String MODEL_PATH_DEFAULT = IAManager.getIaSqlDir() + "/models/qwen2.5-3b-instruct-q4_k_m.gguf";

    private final ILLMRepository llmRepository;
    private final IConsultaSQLRepository consultaRepository;
    private final AuditoriaService auditoriaService;

    /**
     * Inicializa el servicio con las implementaciones por defecto.
     */
    public IASqlService() {
        this.llmRepository = new LLMRepositoryImpl();
        this.consultaRepository = new ConsultaSQLRepositoryImpl();
        this.auditoriaService = new AuditoriaService();
    }

    /**
     * Constructor para inyección de dependencias.
     *
     * @param llmRepository      Repositorio de llaves API LLM.
     * @param consultaRepository Repositorio de ejecución de consultas SQL.
     */
    public IASqlService(ILLMRepository llmRepository, IConsultaSQLRepository consultaRepository) {
        this.llmRepository = llmRepository;
        this.consultaRepository = consultaRepository;
        this.auditoriaService = new AuditoriaService();
    }

    /**
     * Ejecuta una consulta en lenguaje natural usando Gemini como motor por defecto.
     *
     * @param consulta Pregunta en lenguaje natural.
     * @return Resultado de la consulta con columnas, filas y SQL generado.
     * @throws Exception si la consulta está vacía, falla la IA, o el SQL es inseguro.
     */
    public ResultadoConsulta ejecutarConsultaNatural(String consulta) throws Exception {
        return ejecutarConsultaNatural(consulta, "gemini");
    }

    /**
     * Ejecuta una consulta en lenguaje natural con el motor especificado.
     * <p>
     * Flujo: escribe JSON de entrada → ejecuta script Python → lee respuesta JSON →
     * limpia y valida el SQL → ejecuta si es SELECT → registra en auditoría.
     * </p>
     *
     * @param consulta Pregunta en lenguaje natural.
     * @param modo     Motor a utilizar: "gemini" (cloud) o "local" (Qwen2.5-3B).
     * @return Resultado de la consulta con columnas, filas y SQL generado.
     * @throws Exception si la consulta está vacía, no hay API key configurada,
     *                   el SQL es inseguro, o falla la ejecución.
     */
    public ResultadoConsulta ejecutarConsultaNatural(String consulta, String modo) throws Exception {
        try {
            if (consulta == null || consulta.isBlank()) {
                throw new IllegalStateException("La consulta no puede estar vacía");
            }

            if ("local".equals(modo)) {
                escribirInputJson(null, consulta, "local", MODEL_PATH_DEFAULT);
            } else {
                String apiKey = llmRepository.obtenerApiKey();
                if (apiKey == null || apiKey.isBlank()) {
                    throw new IllegalStateException("No hay una API Key configurada. Haz clic en ⚙️ para ingresarla.");
                }

                String apiKeyPlana;
                try{
                    apiKeyPlana = EncriptadorApiKey.desencriptar(apiKey);
                } catch (Exception e) {
                    throw new RuntimeException("Error:No se pudo desencriptar la API KEY "+ e.getMessage());
                }
                escribirInputJson(apiKeyPlana, consulta, "gemini", null);
            }

            String respuestaIA = ejecutarPython();

            String sql = limpiarRespuesta(respuestaIA);

            validarSqlSeguro(sql);

            ResultadoConsulta resultado;
            if (sql.toUpperCase().startsWith("SELECT")) {
                ResultadoConsulta temp = consultaRepository.ejecutarSelect(sql);
                resultado = new ResultadoConsulta(temp.getColumnas(), temp.getFilas(), sql);
            } else {
                resultado = new ResultadoConsulta(List.of(), List.of(), respuestaIA);
            }

            auditoriaService.registrar("IA_SQL", "ConsultaSQL", "CONSULTA", consulta, LoginController.usuarioLogueado.getId());

            return resultado;
        } catch (Exception e) {
            try {
                auditoriaService.registrar("IA_SQL", "ConsultaSQL", "ERROR", "Consulta: " + consulta + " | Error: " + e.getMessage(), LoginController.usuarioLogueado.getId());
            } catch (Exception ignored) {}

            System.err.println("Error en IASqlService: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Escribe el archivo JSON de entrada para el script de Python con la consulta y configuración.
     *
     * @param apiKey    API key de Gemini (nullable si es modo local).
     * @param prompt    Pregunta en lenguaje natural.
     * @param modo      Modo de operación: "gemini" o "local".
     * @param modelPath Ruta al modelo local (nullable si es modo Gemini).
     * @throws IOException si no se puede escribir el archivo.
     */
    private void escribirInputJson(String apiKey, String prompt, String modo, String modelPath) throws IOException {
        File dir = new File(RUTA_IA_SQL);
        dir.mkdirs();

        String json;
        if ("local".equals(modo)) {
            json = String.format("{\"mode\": \"local\", \"model_path\": \"%s\", \"prompt\": \"%s\"}",
                    modelPath.replace("\\", "\\\\").replace("\"", "\\\""),
                    prompt.replace("\"", "\\\"").replace("\n", "\\n"));
        } else {
            json = String.format("{\"mode\": \"gemini\", \"api_key\": \"%s\", \"prompt\": \"%s\"}",
                    apiKey.replace("\"", "\\\""),
                    prompt.replace("\"", "\\\"").replace("\n", "\\n"));
        }

        try (FileWriter fw = new FileWriter(new File(dir, "input.json"))) {
            fw.write(json);
            fw.flush(); 
        }

        System.out.println("Input JSON: " + json);
    }

    /**
     * Obtiene la ruta del ejecutable de Python, buscando primero la versión embebida
     * y luego el Python del sistema.
     *
     * @return Ruta completa al ejecutable de Python.
     */
    private String obtenerPythonPath() {
        String pythonEmbedded = IAManager.getIaDir() + "/python/python.exe";
        if (new File(pythonEmbedded).exists()) {
            return pythonEmbedded;
        }
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            return "python";
        }
        return "python3";
    }

    /**
     * Ejecuta el script principal de Python para IA SQL y retorna la respuesta cruda.
     *
     * @return Respuesta JSON cruda del script de Python.
     * @throws Exception si no se recibe respuesta o el formato es inválido.
     */
    private String ejecutarPython() throws Exception {
        File dir = new File(RUTA_IA_SQL);

        ProcessBuilder pb = new ProcessBuilder(obtenerPythonPath(), "main.py", RUTA_IA_SQL);
        pb.directory(dir);
        pb.redirectErrorStream(true);

        Process proceso = pb.start();
        proceso.waitFor();

        File respuestaFile = new File(dir, "respuesta.json");
        if (!respuestaFile.exists()) {
            throw new RuntimeException("No se recibió respuesta de la IA.");
        }

        String raw;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(respuestaFile), StandardCharsets.UTF_8))) {
            raw = reader.readLine();
        }

        respuestaFile.delete();

        if (raw == null || raw.isBlank()) {
            throw new RuntimeException("Respuesta vacía de la IA.");
        }

        System.out.println("Output JSON (raw): " + raw);

        // raw = {"respuesta": "CONTENIDO"}
        // start apunta al 1er char del contenido, saltando la " de apertura del valor
        int start = raw.indexOf("\"respuesta\": \"") + 14;
        if (start < 14) {
            start = raw.indexOf("\"respuesta\":\"") + 13;
        }
        if (start < 13) {
            throw new RuntimeException("Formato de respuesta inválido.");
        }

        int end = raw.lastIndexOf("\"");
        if (end <= start) {
            throw new RuntimeException("Formato de respuesta inválido.");
        }

        // Extrae el contenido entre comillas y revierte escapes JSON
        return raw.substring(start, end)
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .trim();
    }

    /**
     * Limpia la respuesta de la IA eliminando bloques de código markdown y backticks.
     *
     * @param raw Respuesta cruda de la IA.
     * @return SQL limpio sin formato markdown.
     */
    private String limpiarRespuesta(String raw) {
        return raw.replaceAll("```sql|```|`", "").trim();
    }

    /**
     * Valida que el SQL generado sea seguro antes de ejecutarlo.
     * <p>
     * Verifica que sea un SELECT, bloquea comandos de modificación (DELETE, DROP, UPDATE, etc.)
     * y prohíbe acceso a tablas sensibles (auditoria_eventos, llm, sesion).
     * </p>
     *
     * @param sqlGenerado SQL a validar.
     * @throws IllegalArgumentException si no es un SELECT.
     * @throws SecurityException         si contiene comandos prohibidos o accede a tablas sensibles.
     */
    private void validarSqlSeguro(String sqlGenerado){
        String sqlFormateado = sqlGenerado.toUpperCase()
                .replaceAll("--.*", "") // Elimina comentarios de línea
                .replaceAll("/\\*(?:.|[\\n\\r])*?\\*/", "") // Elimina comentarios de bloque
                .replaceAll("\\s+", " ").trim();

        if(!sqlFormateado.startsWith("SELECT")){
            throw new IllegalArgumentException("Acceso denegado: Solo se permiten consultas de lectura (SELECT).");
        }

        String[] comandosProhibidos = {"DELETE", "DROP", "UPDATE", "INSERT", "ALTER", "CREATE", "TRUNCATE", "REPLACE"};
        for (String comando : comandosProhibidos) {
            if (sqlFormateado.matches(".*\\b" + comando + "\\b.*")) {
                throw new SecurityException("Acceso denegado: Se detectó una operación de modificación no autorizada (" + comando + ").");
            }
        }

        String[] tablasSensibles = { "AUDITORIA-EVENTOS", "LLM", "SESION"};
        for (String tabla : tablasSensibles) {
            if (sqlFormateado.matches(".*\\b" + tabla + "\\b.*")) {
                throw new SecurityException("Acceso denegado: No tienes permisos para consultar la tabla de " + tabla.toLowerCase() + ".");
            }
        }
    }
}
