package com.medvet.shared.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
@ConditionalOnProperty(name = "ai.provider", havingValue = "ollama", matchIfMissing = true)
public class OllamaClient implements IStructuredLlmClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);

    private final String baseUrl;
    private final String model;
    private final long timeoutMs;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OllamaClient(
            @Value("${ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${ollama.model:qwen2.5:3b}") String model,
            @Value("${ollama.timeout-ms:300000}") long timeoutMs) {
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.model = model != null ? model.trim() : "";
        this.timeoutMs = timeoutMs > 0 ? timeoutMs : 300000L;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.min(this.timeoutMs, 15000L)))
                .build();
        this.objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    public boolean isConfigured() {
        return !baseUrl.isBlank() && !model.isBlank();
    }

    @Override
    public String generateStructuredJson(
            String systemInstruction,
            String userPrompt,
            Map<String, Object> responseSchema) {
        if (!isConfigured()) {
            throw new LlmIntegrationException("OLLAMA_BASE_URL e OLLAMA_MODEL devem estar configurados.");
        }

        Map<String, Object> payload = Map.of(
                "model", model,
                "stream", false,
                "format", toJsonSchema(responseSchema),
                "messages", List.of(
                        Map.of("role", "system", "content", systemInstruction),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "options", Map.of("temperature", 0.2)
        );

        try {
            String requestBody = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/chat"))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String apiError = extractApiErrorMessage(response.body());
                log.warn("Ollama retornou HTTP {} para o modelo {}: {}",
                        response.statusCode(), model, apiError);
                throw new LlmIntegrationException(
                        "Falha na comunicação com o Ollama (HTTP " + response.statusCode() + "): "
                                + apiError);
            }

            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("message").path("content").asText(null);
            if (content == null || content.isBlank()) {
                throw new LlmIntegrationException("Ollama retornou uma resposta vazia.");
            }
            return content;
        } catch (LlmIntegrationException e) {
            throw e;
        } catch (HttpTimeoutException e) {
            throw new LlmIntegrationException(
                    "Tempo limite de " + timeoutMs + " ms excedido ao aguardar a resposta do Ollama.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmIntegrationException("Chamada ao Ollama foi interrompida.", e);
        } catch (IOException e) {
            log.warn("Erro de E/S ao chamar o Ollama: {}", e.getMessage());
            throw new LlmIntegrationException("Erro de rede ao consultar o Ollama.", e);
        } catch (Exception e) {
            log.error("Erro inesperado ao processar resposta do Ollama", e);
            throw new LlmIntegrationException("Erro inesperado ao consultar o Ollama.", e);
        }
    }

    private String extractApiErrorMessage(String responseBody) {
        try {
            JsonNode errorMessage = objectMapper.readTree(responseBody).path("error");
            if (errorMessage.isTextual() && !errorMessage.asText().isBlank()) {
                return errorMessage.asText();
            }
        } catch (IOException ignored) {
            // Fall back to the response body when Ollama does not return its standard JSON error.
        }

        String fallback = responseBody == null ? "" : responseBody.trim();
        if (fallback.length() > 500) {
            fallback = fallback.substring(0, 500) + "...";
        }
        return fallback.isEmpty() ? "O servidor não forneceu detalhes do erro." : fallback;
    }

    private Map<String, Object> toJsonSchema(Map<String, Object> schema) {
        Map<String, Object> converted = new LinkedHashMap<>();
        schema.forEach((key, value) -> {
            if ("type".equals(key) && value instanceof String type) {
                converted.put(key, type.toLowerCase());
            } else if (value instanceof Map<?, ?> nestedMap) {
                converted.put(key, convertMap(nestedMap));
            } else if (value instanceof List<?> list) {
                converted.put(key, convertList(list));
            } else {
                converted.put(key, value);
            }
        });

        if ("object".equals(converted.get("type"))) {
            converted.put("additionalProperties", false);
        }
        return converted;
    }

    private Map<String, Object> convertMap(Map<?, ?> source) {
        Map<String, Object> converted = new LinkedHashMap<>();
        source.forEach((key, value) -> {
            if ("type".equals(key) && value instanceof String type) {
                converted.put("type", type.toLowerCase());
            } else if (value instanceof Map<?, ?> nestedMap) {
                converted.put(key.toString(), convertMap(nestedMap));
            } else if (value instanceof List<?> list) {
                converted.put(key.toString(), convertList(list));
            } else {
                converted.put(key.toString(), value);
            }
        });

        if ("object".equals(converted.get("type"))) {
            converted.put("additionalProperties", false);
        }
        return converted;
    }

    private List<Object> convertList(List<?> source) {
        List<Object> converted = new ArrayList<>(source.size());
        for (Object value : source) {
            if (value instanceof Map<?, ?> nestedMap) {
                converted.add(convertMap(nestedMap));
            } else if (value instanceof List<?> nestedList) {
                converted.add(convertList(nestedList));
            } else {
                converted.add(value);
            }
        }
        return converted;
    }

    private static String normalizeBaseUrl(String rawUrl) {
        String clean = rawUrl == null ? "" : rawUrl.trim();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        return clean;
    }
}
