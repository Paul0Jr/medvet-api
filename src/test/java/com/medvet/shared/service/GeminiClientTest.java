package com.medvet.shared.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class GeminiClientTest {

    private HttpServer server;
    private GeminiClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1beta/models/gemini-3.5-flash-lite:generateContent", exchange -> {
            byte[] body = """
                    {"error":{"code":404,"message":"models/gemini-3.5-flash-lite not found"}}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = new GeminiClient(
                "test-api-key",
                "gemini-3.5-flash-lite",
                "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta",
                5000
        );
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void generateStructuredJsonIncludesGeminiErrorDetails() {
        IGeminiClient.GeminiIntegrationException exception = assertThrows(
                IGeminiClient.GeminiIntegrationException.class,
                () -> client.generateStructuredJson("system", "prompt", Map.of("type", "OBJECT"))
        );

        assertTrue(exception.getMessage().contains("HTTP 404"));
        assertTrue(exception.getMessage().contains("models/gemini-3.5-flash-lite not found"));
    }
}
