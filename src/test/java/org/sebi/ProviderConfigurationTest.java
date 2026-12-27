package org.sebi;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;

class ProviderConfigurationTest {
    @Test
    void defaultsToOpenAiAndPreservesLegacyMemory() throws IOException {
        SmallRyeConfig config = configuration(Map.of("OPENAI_API_KEY", "test-openai"));
        assertEquals("openai", config.getValue("avatar.ai.provider", String.class));
        assertEquals("https://api.openai.com/v1/", config.getValue("quarkus.langchain4j.openai.base-url", String.class));
        assertEquals("text-embedding-ada-002", config.getValue("quarkus.langchain4j.openai.embedding-model.model-name", String.class));
        assertEquals("embeddings", config.getValue("quarkus.langchain4j.pgvector.table", String.class));
        assertEquals("gpt-4o", config.getValue("quarkus.langchain4j.openai.bleep.chat-model.model-name", String.class));
    }

    @Test
    void selectsOpenRouterAndConfiguresTextModelsIndependently() throws IOException {
        SmallRyeConfig config = configuration(Map.of(
                "AVATAR_AI_PROVIDER", "openrouter",
                "OPENROUTER_API_KEY", "test-router",
                "AVATAR_DISCUSSION_MODEL", "custom/discussion"));
        assertEquals("https://openrouter.ai/api/v1/", config.getValue("quarkus.langchain4j.openai.base-url", String.class));
        assertEquals("custom/discussion", config.getValue("quarkus.langchain4j.openai.vanillaopenai.chat-model.model-name", String.class));
        assertEquals("openai/gpt-4o", config.getValue("quarkus.langchain4j.openai.reflection.chat-model.model-name", String.class));
        assertEquals("openai/gpt-4o", config.getValue("quarkus.langchain4j.openai.bleep.chat-model.model-name", String.class));
        assertEquals(MemoryTableConfigInterceptor.tableName("embeddings", "openrouter", "openai/text-embedding-3-small"),
                config.getValue("quarkus.langchain4j.pgvector.table", String.class));
    }

    private static SmallRyeConfig configuration(Map<String, String> overrides) throws IOException {
        return new SmallRyeConfigBuilder()
                .addDefaultInterceptors()
                .withInterceptors(new MemoryTableConfigInterceptor())
                .withSources(new PropertiesConfigSource(
                        ProviderConfigurationTest.class.getResource("/application.properties")),
                        new PropertiesConfigSource(overrides, "test", 500))
                .build();
    }
}
