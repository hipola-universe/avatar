package org.sebi;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

public class MockAiServer implements QuarkusTestResourceLifecycleManager {
    static final List<Request> requests = new CopyOnWriteArrayList<>();
    private static final ObjectMapper JSON = new ObjectMapper();
    private HttpServer server;

    record Request(String path, String authorization, JsonNode body) {}

    @Override
    public Map<String, String> start() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/v1/", this::respond);
            server.start();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return Map.of(
                "avatar.ai.provider", "openrouter",
                "avatar.ai.openrouter.base-url", "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/",
                "avatar.ai.openrouter.api-key", "test-key",
                "quarkus.langchain4j.openai.vanillaopenai.chat-model.model-name", "discussion-model",
                "quarkus.langchain4j.openai.reflection.chat-model.model-name", "reflection-model",
                "quarkus.langchain4j.openai.bleep.chat-model.model-name", "bleep-model",
                "quarkus.langchain4j.openai.vanillaopenai.image-model.model-name", "image-model",
                "quarkus.langchain4j.openai.embedding-model.model-name", "embedding-model");
    }

    private void respond(HttpExchange exchange) throws IOException {
        JsonNode body = JSON.readTree(exchange.getRequestBody());
        String path = exchange.getRequestURI().getPath();
        requests.add(new Request(path, exchange.getRequestHeaders().getFirst("Authorization"), body));
        if (path.endsWith("/embeddings") && body.toString().contains("simulate-error")) {
            byte[] error = "{\"error\":{\"message\":\"invalid test key\"}}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(401, error.length);
            exchange.getResponseBody().write(error);
            exchange.close();
            return;
        }
        String response;
        if (path.endsWith("/embeddings")) {
            response = "{\"object\":\"list\",\"data\":[{\"object\":\"embedding\",\"index\":0,\"embedding\":["
                    + "0.01,".repeat(1535) + "0.01]}],\"model\":\"embedding-model\",\"usage\":{\"prompt_tokens\":1,\"total_tokens\":1}}";
        } else if (path.endsWith("/images/generations")) {
            response = body.path("prompt").asText().contains("url-image")
                    ? "{\"created\":1,\"data\":[{\"url\":\"https://example.test/image.png\",\"media_type\":\"image/png\"}],\"expires_at\":1234}"
                    : "{\"created\":1,\"data\":[{\"b64_json\":\"aGVsbG8=\",\"media_type\":\"image/png\"}],\"usage\":{\"cost\":0.01}}";
        } else if (path.endsWith("/chat/completions")) {
            String content = body.path("model").asText().equals("bleep-model")
                    ? "{\"avatar\":\"bob\",\"message\":\"hello\"}" : "hello";
            response = JSON.writeValueAsString(Map.of("id", "test", "object", "chat.completion", "created", 1,
                    "model", body.path("model").asText(), "choices", List.of(Map.of("index", 0,
                            "message", Map.of("role", "assistant", "content", content), "finish_reason", "stop"))));
        } else {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    @Override
    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }
}
