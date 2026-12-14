package com.medvet.shared.service;

import java.util.Map;

/**
 * Cliente para chamadas estruturadas à API do Google Gemini.
 */
public interface IGeminiClient {

    /**
     * Indica se a chave da API do Gemini está configurada.
     */
    boolean isConfigured();

    /**
     * Envia um prompt com schema JSON obrigatório e retorna o JSON bruto gerado pelo modelo.
     */
    String generateStructuredJson(String systemInstruction, String userPrompt, Map<String, Object> responseSchema);

    class GeminiIntegrationException extends RuntimeException {
        public GeminiIntegrationException(String message) {
            super(message);
        }

        public GeminiIntegrationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
