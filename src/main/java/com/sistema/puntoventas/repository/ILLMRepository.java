package com.sistema.puntoventas.repository;

/**
 * Contrato de persistencia para la gestión de llaves API de LLM.
 * <p>
 * Define las operaciones para almacenar, eliminar y obtener la API key
 * utilizada por el subsistema de IA SQL (Gemini). La llave se almacena
 * en la tabla {@code llm} y debe estar encriptada.
 * </p>
 */
public interface ILLMRepository {

    /**
     * Almacena o actualiza la API key de Gemini en la base de datos.
     * <p>
     * La llave debe venir encriptada antes de ser almacenada.
     * </p>
     *
     * @param apiKey API key encriptada a almacenar.
     */
    void guardarApiKey(String apiKey);

    /**
     * Elimina la API key almacenada en la base de datos.
     */
    void eliminarApiKey();

    /**
     * Obtiene la API key encriptada almacenada en la base de datos.
     *
     * @return API key encriptada, o {@code null} si no hay ninguna configurada.
     */
    String obtenerApiKey();
}
