package com.medvet.shared.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

class OllamaClientTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private HttpServer server;
    private AtomicReference<String> requestBody;
    private int responseStatus;
    private String responseBody;
    private OllamaClient client;

    @BeforeEach
    void setUp() throws IOException {
        requestBody = new AtomicReference<>();
        responseStatus = 200;
        responseBody = """
                {"message":{"content":"{\\"overallStrategy\\":\\"Plano válido\\",\\"semesters\\":[],\\"warnings\\":[]}"}}
                """;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/chat", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(responseStatus, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = new OllamaClient("http://127.0.0.1:" + server.getAddress().getPort(), "qwen2.5:3b", 5000);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void generateStructuredJsonSendsSchemaAndReturnsMessageContent() throws Exception {
        Map<String, Object> subjectIdsSchema = Map.of(
                "type", "ARRAY",
                "items", Map.of("type", "INTEGER"));
        Map<String, Object> semesterSchema = Map.of(
                "type", "OBJECT",
                "properties", Map.of("subjectIds", subjectIdsSchema),
                "required", List.of("subjectIds"));
        Map<String, Object> semestersSchema = Map.of(
                "type", "ARRAY",
                "items", semesterSchema);
        Map<String, Object> schema = Map.of(
                "type", "OBJECT",
                "properties", Map.of("semesters", semestersSchema),
                "required", List.of("semesters"));

        String result = client.generateStructuredJson("system rules", "student data", schema);

        assertTrue(client.isConfigured());
        assertTrue(result.contains("\"overallStrategy\":\"Plano válido\""));
        JsonNode request = objectMapper.readTree(requestBody.get());
        assertEquals("qwen2.5:3b", request.path("model").asText());
        assertFalse(request.path("stream").asBoolean());
        assertEquals("system rules", request.path("messages").get(0).path("content").asText());
        assertEquals("object", request.path("format").path("type").asText());
        assertEquals("array", request.path("format").path("properties").path("semesters").path("type").asText());
        assertFalse(request.path("format").path("additionalProperties").asBoolean());
    }

    @Test
    void generateStructuredJsonReportsHttpErrors() {
        responseStatus = 503;
        responseBody = "Ollama indisponível";

        IStructuredLlmClient.LlmIntegrationException exception = assertThrows(
                IStructuredLlmClient.LlmIntegrationException.class,
                () -> client.generateStructuredJson("system", "prompt", Map.of("type", "OBJECT")));

        assertTrue(exception.getMessage().contains("HTTP 503"));
    }

    @Test
    void generateStructuredJsonIncludesModelNotFoundDetails() {
        responseStatus = 404;
        responseBody = """
                {"error":"model 'qwen2.5:3b' not found, try pulling it first"}
                """;

        IStructuredLlmClient.LlmIntegrationException exception = assertThrows(
                IStructuredLlmClient.LlmIntegrationException.class,
                () -> client.generateStructuredJson("system", "prompt", Map.of("type", "OBJECT")));

        assertTrue(exception.getMessage().contains("HTTP 404"));
        assertTrue(exception.getMessage().contains("model 'qwen2.5:3b' not found"));
    }

    @Test
    void isConfiguredRequiresModelAndBaseUrl() {
        OllamaClient missingModel = new OllamaClient("http://localhost:11434", "", 1000);
        OllamaClient missingUrl = new OllamaClient("", "qwen2.5:3b", 1000);

        assertFalse(missingModel.isConfigured());
        assertFalse(missingUrl.isConfigured());
    }
}
