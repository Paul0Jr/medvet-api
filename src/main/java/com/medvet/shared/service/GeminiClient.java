package com.medvet.shared.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
@ConditionalOnProperty(name = "ai.provider", havingValue = "gemini")
public class GeminiClient implements IGeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final long timeoutMs;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public GeminiClient(
            @Value("${gemini.api-key:}") String apiKey,
            @Value("${gemini.model:gemini-3.5-flash-lite}") String model,
            @Value("${gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${gemini.timeout-ms:15000}") long timeoutMs) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = (model != null && !model.trim().isEmpty()) ? model.trim() : "gemini-3.5-flash-lite";
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.timeoutMs = timeoutMs > 0 ? timeoutMs : 15000L;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(this.timeoutMs))
                .build();
        this.objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    @Override
    public String generateStructuredJson(String systemInstruction, String userPrompt, Map<String, Object> responseSchema) {
        if (!isConfigured()) {
            throw new GeminiIntegrationException("GEMINI_API_KEY não está configurada.");
        }

        String endpoint = baseUrl + "/models/" + model + ":generateContent";
        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of(
                        "parts", List.of(Map.of("text", systemInstruction))
                ),
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", userPrompt))
                        )
                ),
                "generationConfig", Map.of(
                        "temperature", 0.0,
                        "responseMimeType", "application/json",
                        "responseSchema", responseSchema
                )
        );

        try {
            String requestBody = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String apiError = extractApiErrorMessage(response.body());
                log.warn("API do Gemini retornou HTTP {} para o modelo {}: {}",
                        response.statusCode(), model, apiError);
                throw new GeminiIntegrationException(
                        "Falha na comunicação com a API do Gemini (HTTP " + response.statusCode() + "): "
                                + apiError);
            }

            return extractTextFromResponse(response.body());
        } catch (GeminiIntegrationException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GeminiIntegrationException("Chamada à API do Gemini interrompida.", e);
        } catch (IOException e) {
            log.warn("Erro de E/S ao chamar a API do Gemini: {}", e.getMessage());
            throw new GeminiIntegrationException("Erro de rede ao consultar a API do Gemini.", e);
        } catch (Exception e) {
            log.error("Erro inesperado ao processar resposta do Gemini", e);
            throw new GeminiIntegrationException("Erro inesperado ao consultar a API do Gemini.", e);
        }
    }

    private String extractTextFromResponse(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            throw new GeminiIntegrationException("API do Gemini não retornou candidatos válidos.");
        }

        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            throw new GeminiIntegrationException("Resposta do Gemini veio sem conteúdo.");
        }

        String text = parts.get(0).path("text").asText(null);
        if (text == null || text.isBlank()) {
            throw new GeminiIntegrationException("Texto estruturado vazio na resposta do Gemini.");
        }

        return text;
    }

    private String extractApiErrorMessage(String responseBody) {
        try {
            JsonNode errorMessage = objectMapper.readTree(responseBody).path("error").path("message");
            if (errorMessage.isTextual() && !errorMessage.asText().isBlank()) {
                return errorMessage.asText();
            }
        } catch (JsonProcessingException ignored) {
            // Fall back to the response body when Gemini does not return its standard JSON error.
        }

        String fallback = responseBody == null ? "" : responseBody.trim();
        if (fallback.length() > 500) {
            fallback = fallback.substring(0, 500) + "...";
        }
        return fallback.isEmpty() ? "A API não forneceu detalhes do erro." : fallback;
    }

    private static String normalizeBaseUrl(String rawUrl) {
        String clean = (rawUrl == null || rawUrl.isBlank())
                ? "https://generativelanguage.googleapis.com/v1beta"
                : rawUrl.trim();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        return clean;
    }
}
