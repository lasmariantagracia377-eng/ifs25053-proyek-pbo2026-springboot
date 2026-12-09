package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import org.delcom.ifs25053proyekpbo2026springboot.domain.port.IRecommendationEngine;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Mesin rekomendasi berbasis AI (mendukung endpoint OpenAI-compatible Chat Completions dan Anthropic Messages API).
 */
public class ClaudeRecommendationEngine implements IRecommendationEngine {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(12);
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final AiHttpTransport transport;
    private final PromptBuilder promptBuilder;
    private final AiResponseParser parser;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String apiKey;
    private final String model;

    public ClaudeRecommendationEngine(
            AiHttpTransport transport,
            PromptBuilder promptBuilder,
            AiResponseParser parser,
            ObjectMapper objectMapper,
            String baseUrl,
            String apiKey,
            String model
    ) {
        this.transport = transport;
        this.promptBuilder = promptBuilder;
        this.parser = parser;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public List<RecommendationItem> recommend(RecommendationContext context) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiUnavailableException("API key AI belum dikonfigurasi");
        }
        boolean anthropic = baseUrl.trim().endsWith("/messages");
        String targetUrl = anthropic ? baseUrl.trim() : resolveChatCompletionsUrl(baseUrl);
        Map<String, Object> requestBody = anthropic
                ? buildAnthropicBody(context)
                : buildOpenAiBody(context);
        Map<String, String> headers = anthropic
                ? Map.of(
                        "x-api-key", apiKey.trim(),
                        "anthropic-version", ANTHROPIC_VERSION,
                        "content-type", "application/json")
                : Map.of(
                        "Authorization", "Bearer " + apiKey.trim(),
                        "Content-Type", "application/json");

        AiHttpTransport.HttpResult result = transport.post(
                targetUrl,
                headers,
                objectMapper.writeValueAsString(requestBody),
                CONNECT_TIMEOUT,
                REQUEST_TIMEOUT
        );
        if (result.statusCode() < 200 || result.statusCode() >= 300) {
            throw new AiUnavailableException("Server AI mengembalikan status " + result.statusCode());
        }
        return parser.parse(result.body(), context);
    }

    private Map<String, Object> buildAnthropicBody(RecommendationContext context) {
        return Map.of(
                "model", model.trim(),
                "max_tokens", 700,
                "system", promptBuilder.buildSystemPrompt(),
                "messages", List.of(Map.of(
                        "role", "user",
                        "content", promptBuilder.buildUserPrompt(context)
                ))
        );
    }

    private Map<String, Object> buildOpenAiBody(RecommendationContext context) {
        return Map.of(
                "model", model.trim(),
                "max_tokens", 700,
                "messages", List.of(
                        Map.of("role", "system", "content", promptBuilder.buildSystemPrompt()),
                        Map.of("role", "user", "content", promptBuilder.buildUserPrompt(context))
                )
        );
    }

    private static String resolveChatCompletionsUrl(String url) {
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.endsWith("/chat/completions") ? trimmed : trimmed + "/chat/completions";
    }
}
