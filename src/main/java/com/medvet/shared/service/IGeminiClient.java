package com.medvet.shared.service;

/**
 * Compatibility interface for the Gemini implementation.
 */
public interface IGeminiClient extends IStructuredLlmClient {

    class GeminiIntegrationException extends IStructuredLlmClient.LlmIntegrationException {
        public GeminiIntegrationException(String message) {
            super(message);
        }

        public GeminiIntegrationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
