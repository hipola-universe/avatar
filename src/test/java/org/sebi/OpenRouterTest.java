package org.sebi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import javax.sql.DataSource;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;

import dev.langchain4j.model.embedding.EmbeddingModel;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
@QuarkusTestResource(MockAiServer.class)
class OpenRouterTest {
    @Inject DiscussionBot discussion;
    @Inject ReflectionBot reflection;
    @Inject BleepBot bleep;
    @Inject ImageBot image;
    @Inject EmbeddingModel embeddings;
    @Inject ReflectionIngestor ingestor;
    @Inject DataSource dataSource;

    @Test
    void routesModelsAndKeepsMemoriesInTheSelectedTable() throws Exception {
        MockAiServer.requests.clear();
        assertEquals(1536, embeddings.embed("memory").content().dimension());
        assertEquals("hello", discussion.chat(1, "a unique conversation", "bob", "alice", "friendly"));
        assertEquals("hello", reflection.reflect(1, "bob", "alice"));
        assertEquals("hello", bleep.bleep(1, "bob").getMessage());
        assertEquals("aGVsbG8=", image.generateImage("hello").base64Data());
        assertEquals("https://example.test/image.png", image.generateImage("url-image").url().toString());
        ingestor.ingestReflection("a stored memory");

        assertRequest("/v1/embeddings", "embedding-model");
        assertRequest("/v1/chat/completions", "discussion-model");
        assertRequest("/v1/chat/completions", "reflection-model");
        assertRequest("/v1/chat/completions", "bleep-model");
        assertRequest("/v1/images/generations", "image-model");
        assertTrue(MockAiServer.requests.stream().anyMatch(request ->
                request.body().path("model").asText().equals("reflection-model")
                        && request.body().path("messages").toString().contains("a unique conversation")));
        assertThrows(RuntimeException.class, () -> embeddings.embed("simulate-error"));

        String table = ConfigProvider.getConfig().getValue("quarkus.langchain4j.pgvector.table", String.class);
        assertEquals(MemoryTableConfigInterceptor.tableName("embeddings", "openrouter", "embedding-model"), table);
        try (Connection connection = dataSource.getConnection();
                var statement = connection.prepareStatement("select to_regclass(?)")) {
            statement.setString(1, table);
            try (var result = statement.executeQuery()) {
                assertTrue(result.next());
                assertNotNull(result.getString(1));
            }
        }
        try (Connection connection = dataSource.getConnection();
                var statement = connection.createStatement();
                var result = statement.executeQuery("select count(*) from " + table)) {
            assertTrue(result.next());
            assertTrue(result.getInt(1) > 0);
        }
    }

    private static void assertRequest(String path, String model) {
        assertTrue(MockAiServer.requests.stream().anyMatch(request -> request.path().equals(path)
                && request.authorization().equals("Bearer test-key")
                && request.body().path("model").asText().equals(model)), path + " / " + model);
    }
}
