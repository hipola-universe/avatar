package org.sebi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MemoryTableConfigInterceptorTest {

    @Test
    void preservesExistingOpenAiMemory() {
        assertEquals("embeddings", MemoryTableConfigInterceptor.tableName("embeddings", "openai", "text-embedding-ada-002"));
    }

    @Test
    void isolatesProviderAndEmbeddingModel() {
        String first = MemoryTableConfigInterceptor.tableName("embeddings", "openrouter", "openai/text-embedding-3-small");
        assertEquals(first, MemoryTableConfigInterceptor.tableName("embeddings", "openrouter", "openai/text-embedding-3-small"));
        assertNotEquals(first, MemoryTableConfigInterceptor.tableName("embeddings", "openai", "openai/text-embedding-3-small"));
        assertNotEquals(first, MemoryTableConfigInterceptor.tableName("embeddings", "openrouter", "openai/text-embedding-ada-002"));
        assertThrows(IllegalArgumentException.class,
                () -> MemoryTableConfigInterceptor.tableName("unsafe-name", "openrouter", "model"));
    }
}
