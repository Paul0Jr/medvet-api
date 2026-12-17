package com.medvet.shared.service;

import java.util.Map;

public interface IStructuredLlmClient {

    boolean isConfigured();

    String generateStructuredJson(String systemInstruction, String userPrompt, Map<String, Object> responseSchema);

    class LlmIntegrationException extends RuntimeException {
        public LlmIntegrationException(String message) {
            super(message);
        }

        public LlmIntegrationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
