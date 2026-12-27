package org.sebi;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AiConfigurationTest {
    @Test
    void rejectsConflictingOpenRouterCredentialsOrEndpoints() {
        AiConfiguration config = new AiConfiguration();
        config.provider = "openrouter";
        config.openRouterKey = config.apiKey = config.discussionKey = config.reflectionKey = config.bleepKey = "router-key";
        config.openRouterUrl = config.baseUrl = config.discussionUrl = config.reflectionUrl = config.bleepUrl = "https://router.test/";
        assertDoesNotThrow(() -> config.validate(null));
        config.discussionKey = "old-openai-key";
        assertThrows(IllegalStateException.class, () -> config.validate(null));
        config.discussionKey = "router-key";
        config.bleepUrl = "https://other.test/";
        assertThrows(IllegalStateException.class, () -> config.validate(null));
    }

    @Test
    void rejectsMissingKeyAndUnknownProvider() {
        AiConfiguration config = new AiConfiguration();
        config.provider = "openai";
        config.apiKey = config.discussionKey = config.reflectionKey = config.bleepKey = "";
        assertThrows(IllegalStateException.class, () -> config.validate(null));
        config.provider = "unknown";
        assertThrows(IllegalArgumentException.class, () -> config.validate(null));
    }
}
