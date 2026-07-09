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
import com.sistema.puntoventas.modelo.AuditoriaEvento;
import com.sistema.puntoventas.controller.LoginController;
public class IASqlService {

    private static final String RUTA_IA_SQL = IAManager.getIaSqlDir();
    private static final String MODEL_PATH_DEFAULT = IAManager.getIaSqlDir() + "/models/qwen2.5-3b-instruct-q4_k_m.gguf";

    private final ILLMRepository llmRepository;
    private final IConsultaSQLRepository consultaRepository;
    private final AuditoriaService auditoriaService;

    public IASqlService() {
        this.llmRepository = new LLMRepositoryImpl();
        this.consultaRepository = new ConsultaSQLRepositoryImpl();
        this.auditoriaService = new AuditoriaService();
    }

    public IASqlService(ILLMRepository llmRepository, IConsultaSQLRepository consultaRepository) {
        this.llmRepository = llmRepository;
        this.consultaRepository = consultaRepository;
        this.auditoriaService = new AuditoriaService();
    }

    public ResultadoConsulta ejecutarConsultaNatural(String consulta) throws Exception {
        return ejecutarConsultaNatural(consulta, "gemini");
    }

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

            AuditoriaEvento evento = new AuditoriaEvento();
            evento.setModulo("IA_SQL");
            evento.setEntidad("ConsultaSQL");
            evento.setAccion("CONSULTA");
            evento.setDetalle(consulta);
            evento.setIdUsuario(LoginController.usuarioLogueado.getId());
            auditoriaService.registrarEvento(evento);

            return resultado;
        } catch (Exception e) {
            try {
                AuditoriaEvento evento = new AuditoriaEvento();
                evento.setModulo("IA_SQL");
                evento.setEntidad("ConsultaSQL");
                evento.setAccion("ERROR");
                evento.setDetalle("Consulta: " + consulta);
                evento.setIdUsuario(LoginController.usuarioLogueado.getId());
                auditoriaService.registrarEvento(evento);
            } catch (Exception ignored) {}

            System.err.println("Error en IASqlService: " + e.getMessage());
            throw e;
        }
    }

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

    private String limpiarRespuesta(String raw) {
        return raw.replaceAll("```sql|```|`", "").trim();
    }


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
