package org.sebi;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import io.smallrye.config.ConfigSourceInterceptor;
import io.smallrye.config.ConfigSourceInterceptorContext;
import io.smallrye.config.ConfigValue;
import jakarta.annotation.Priority;

@Priority(3400)
public class MemoryTableConfigInterceptor implements ConfigSourceInterceptor {

    private static final String TABLE = "quarkus.langchain4j.pgvector.table";

    @Override
    public ConfigValue getValue(ConfigSourceInterceptorContext context, String name) {
        ConfigValue value = context.proceed(name);
        if (!TABLE.equals(name)) {
            return value;
        }
        ConfigValue provider = context.restart("avatar.ai.provider");
        ConfigValue model = context.restart("quarkus.langchain4j.openai.embedding-model.model-name");
        if (provider == null || model == null || provider.getValue() == null || model.getValue() == null) {
            return value;
        }
        String base = value == null ? "embeddings" : value.getValue();
        return ConfigValue.builder().withName(name)
                .withValue(tableName(base, provider.getValue(), model.getValue()))
                .withConfigSourceName("avatar-memory-table").withConfigSourceOrdinal(300).build();
    }

    static String tableName(String base, String provider, String model) {
        if (provider.equals("openai") && model.equals("text-embedding-ada-002")) {
            return base;
        }
        if (!base.matches("[a-z_][a-z0-9_]{0,28}")) {
            throw new IllegalArgumentException("The pgvector table name must contain at most 29 lowercase letters, digits or underscores");
        }
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest((provider + "\n" + model).getBytes(StandardCharsets.UTF_8));
            return base + "_" + HexFormat.of().formatHex(hash, 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }
}
