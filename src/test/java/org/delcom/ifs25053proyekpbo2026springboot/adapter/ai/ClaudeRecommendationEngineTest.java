package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Occasion;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.TasteProfile;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClaudeRecommendationEngineTest {

    private static final RecommendationContext CONTEXT = new RecommendationContext(
            RecommendationMode.EXPLORE,
            new RecommendationRequest(RecommendationMode.EXPLORE, Occasion.NGEMIL, 25_000L, "Balige", null),
            List.of(),
            new TasteProfile(0, List.of(), null, 0, List.of(), List.of()),
            3
    );

    @Test
    void callsAnthropicContractAndParsesSuccessfulResponse() {
        ObjectMapper mapper = new ObjectMapper();
        PromptBuilder pb = new PromptBuilder(mapper);
        AiResponseParser parser = new AiResponseParser(mapper);

        AiHttpTransport transport = (url, headers, body, ct, rt) -> {
            assertThat(url).isEqualTo("https://api.anthropic.com/v1/messages");
            assertThat(headers).containsEntry("x-api-key", "sk-test")
                    .containsEntry("anthropic-version", "2023-06-01")
                    .containsEntry("content-type", "application/json");
            assertThat(body).contains("claude-haiku-4-5");
            return new AiHttpTransport.HttpResult(200, """
                    {"content":[{"text":"{\\"items\\":[{\\"placeId\\":null,\\"title\\":\\"Martabak\\",\\"reason\\":\\"Cocok\\",\\"searchQuery\\":\\"martabak balige\\"}]}"}]}
                    """);
        };

        ClaudeRecommendationEngine engine = new ClaudeRecommendationEngine(
                transport, pb, parser, mapper, "https://api.anthropic.com/v1/messages", "sk-test", "claude-haiku-4-5");
        List<RecommendationItem> items = engine.recommend(CONTEXT);
        assertThat(items).hasSize(1);
        assertThat(items.getFirst().title()).isEqualTo("Martabak");
    }

    @Test
    void callsOpenAiCompatibleEndpointAndNormalizesUrl() {
        ObjectMapper mapper = new ObjectMapper();
        PromptBuilder pb = new PromptBuilder(mapper);
        AiResponseParser parser = new AiResponseParser(mapper);

        AiHttpTransport transportFromBase = (url, headers, body, ct, rt) -> {
            assertThat(url).isEqualTo("https://delcom.org/api/v1/chat/completions");
            assertThat(headers).containsEntry("Authorization", "Bearer llm-test")
                    .containsEntry("Content-Type", "application/json");
            assertThat(body).contains("\"model\":\"deepseek-v4-flash\"")
                    .contains("\"role\":\"system\"")
                    .contains("\"role\":\"user\"");
            return new AiHttpTransport.HttpResult(200, """
                    {"choices":[{"message":{"content":"{\\"items\\":[{\\"placeId\\":null,\\"title\\":\\"Pisang Goreng\\",\\"reason\\":\\"Cocok buat ngemil\\",\\"searchQuery\\":\\"pisang goreng\\"}]}"}}]}
                    """);
        };

        ClaudeRecommendationEngine fromBase = new ClaudeRecommendationEngine(
                transportFromBase, pb, parser, mapper, "https://delcom.org/api/v1/", " llm-test ", "deepseek-v4-flash ");
        assertThat(fromBase.recommend(CONTEXT).getFirst().title()).isEqualTo("Pisang Goreng");

        AiHttpTransport transportDirect = (url, headers, body, ct, rt) -> {
            assertThat(url).isEqualTo("https://delcom.org/api/v1/chat/completions");
            return new AiHttpTransport.HttpResult(200, """
                    {"choices":[{"message":{"content":"{\\"items\\":[{\\"placeId\\":null,\\"title\\":\\"Kue Balok\\",\\"reason\\":\\"Hangat\\",\\"searchQuery\\":\\"kue balok\\"}]}"}}]}
                    """);
        };

        ClaudeRecommendationEngine direct = new ClaudeRecommendationEngine(
                transportDirect, pb, parser, mapper, "https://delcom.org/api/v1/chat/completions", "llm-test", "deepseek-v4-flash");
        assertThat(direct.recommend(CONTEXT).getFirst().title()).isEqualTo("Kue Balok");
    }

    @Test
    void throwsAiUnavailableWhenKeyMissingOrStatusNon2xx() {
        ObjectMapper mapper = new ObjectMapper();
        PromptBuilder pb = new PromptBuilder(mapper);
        AiResponseParser parser = new AiResponseParser(mapper);

        ClaudeRecommendationEngine noKey = new ClaudeRecommendationEngine(
                (u, h, b, c, r) -> new AiHttpTransport.HttpResult(200, "{}"),
                pb, parser, mapper, "http://localhost", null, "claude-haiku-4-5");
        assertThatThrownBy(() -> noKey.recommend(CONTEXT)).isInstanceOf(AiUnavailableException.class);

        ClaudeRecommendationEngine blankKey = new ClaudeRecommendationEngine(
                (u, h, b, c, r) -> new AiHttpTransport.HttpResult(200, "{}"),
                pb, parser, mapper, "http://localhost", "  ", "claude-haiku-4-5");
        assertThatThrownBy(() -> blankKey.recommend(CONTEXT)).isInstanceOf(AiUnavailableException.class);

        ClaudeRecommendationEngine serverError = new ClaudeRecommendationEngine(
                (u, h, b, c, r) -> new AiHttpTransport.HttpResult(503, "busy"),
                pb, parser, mapper, "http://localhost", "sk-test", "claude-haiku-4-5");
        assertThatThrownBy(() -> serverError.recommend(CONTEXT)).isInstanceOf(AiUnavailableException.class);

        ClaudeRecommendationEngine clientError = new ClaudeRecommendationEngine(
                (u, h, b, c, r) -> new AiHttpTransport.HttpResult(199, "odd"),
                pb, parser, mapper, "http://localhost", "sk-test", "claude-haiku-4-5");
        assertThatThrownBy(() -> clientError.recommend(CONTEXT)).isInstanceOf(AiUnavailableException.class);
    }
}
