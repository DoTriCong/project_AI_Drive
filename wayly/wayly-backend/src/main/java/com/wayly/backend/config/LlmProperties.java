package com.wayly.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Cấu hình nhà cung cấp LLM. Chọn bằng wayly.llm.provider (biến môi trường LLM_PROVIDER):
 * "gemini" = Google AI Studio, "openrouter" = OpenRouter.
 */
@ConfigurationProperties("wayly.llm")
public record LlmProperties(
        @DefaultValue("gemini") String provider,
        @DefaultValue("90") int timeoutSeconds,
        @DefaultValue Provider gemini,
        @DefaultValue Provider openrouter) {

    public record Provider(String apiKey, String model, String baseUrl) {
    }

    public boolean isOpenRouter() {
        return "openrouter".equalsIgnoreCase(provider == null ? "" : provider.trim());
    }

    /** Cấu hình của nhà cung cấp đang được chọn. */
    public Provider active() {
        return isOpenRouter() ? openrouter : gemini;
    }

    public String displayName() {
        return isOpenRouter() ? "OpenRouter" : "Google AI Studio (Gemini)";
    }

    public String keyEnvName() {
        return isOpenRouter() ? "OPENROUTER_API_KEY" : "GEMINI_API_KEY";
    }
}
