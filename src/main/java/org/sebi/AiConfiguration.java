package org.sebi;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.quarkus.runtime.StartupEvent;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

@ApplicationScoped
public class AiConfiguration {

    @ConfigProperty(name = "avatar.ai.provider")
    String provider;

    @ConfigProperty(name = "quarkus.langchain4j.openai.api-key", defaultValue = "")
    String apiKey;

    @ConfigProperty(name = "avatar.ai.openrouter.api-key", defaultValue = "")
    String openRouterKey;

    @ConfigProperty(name = "avatar.ai.openrouter.base-url")
    String openRouterUrl;

    @ConfigProperty(name = "quarkus.langchain4j.openai.base-url")
    String baseUrl;

    @ConfigProperty(name = "quarkus.langchain4j.openai.vanillaopenai.api-key", defaultValue = "")
    String discussionKey;

    @ConfigProperty(name = "quarkus.langchain4j.openai.reflection.api-key", defaultValue = "")
    String reflectionKey;

    @ConfigProperty(name = "quarkus.langchain4j.openai.bleep.api-key", defaultValue = "")
    String bleepKey;

    @ConfigProperty(name = "quarkus.langchain4j.openai.vanillaopenai.base-url")
    String discussionUrl;

    @ConfigProperty(name = "quarkus.langchain4j.openai.reflection.base-url")
    String reflectionUrl;

    @ConfigProperty(name = "quarkus.langchain4j.openai.bleep.base-url")
    String bleepUrl;

    void validate(@Observes @Priority(1) StartupEvent event) {
        if (!provider.equals("openai") && !provider.equals("openrouter")) {
            throw new IllegalArgumentException("AVATAR_AI_PROVIDER must be openai or openrouter");
        }
        if (apiKey.isBlank() || discussionKey.isBlank() || reflectionKey.isBlank() || bleepKey.isBlank()) {
            throw new IllegalStateException("Set " + (provider.equals("openai") ? "OPENAI_API_KEY" : "OPENROUTER_API_KEY"));
        }
        if (provider.equals("openrouter")
                && (openRouterKey.isBlank() || !openRouterKey.equals(apiKey) || !openRouterKey.equals(discussionKey)
                        || !openRouterKey.equals(reflectionKey) || !openRouterKey.equals(bleepKey)
                        || !openRouterUrl.equals(baseUrl) || !openRouterUrl.equals(discussionUrl)
                        || !openRouterUrl.equals(reflectionUrl) || !openRouterUrl.equals(bleepUrl))) {
            throw new IllegalStateException("OpenRouter configuration conflicts with OpenAI client overrides; "
                    + "remove conflicting API key or base URL overrides");
        }
    }
}
