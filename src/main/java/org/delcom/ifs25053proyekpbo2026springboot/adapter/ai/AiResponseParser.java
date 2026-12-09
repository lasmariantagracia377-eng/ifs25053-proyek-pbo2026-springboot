package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Pengurai respons JSON dari OpenAI Chat Completions atau Anthropic Messages API menjadi RecommendationItem yang tervalidasi.
 */
public class AiResponseParser {

    private final ObjectMapper objectMapper;

    public AiResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<RecommendationItem> parse(String rawResponse, RecommendationContext context) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new AiUnavailableException("Respons AI kosong");
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            String jsonText = extractTextContent(root, rawResponse);
            JsonNode payload = objectMapper.readTree(stripCodeFences(jsonText));
            JsonNode itemsNode = payload.path("items");
            if (!itemsNode.isArray()) {
                throw new AiUnavailableException("Format item rekomendasi AI tidak valid");
            }
            Set<Integer> validCandidateIds = context.candidates().stream()
                    .map(Place::id)
                    .collect(Collectors.toSet());

            List<RecommendationItem> result = new ArrayList<>();
            for (JsonNode node : itemsNode) {
                if (result.size() >= context.maxResults()) {
                    break;
                }
                RecommendationItem parsed = parseItem(node, context.mode(), validCandidateIds);
                if (parsed != null) {
                    result.add(parsed);
                }
            }
            if (result.isEmpty()) {
                throw new AiUnavailableException("AI tidak mengembalikan rekomendasi yang sesuai");
            }
            return result;
        } catch (JacksonException e) {
            throw new AiUnavailableException("Gagal mengurai JSON respons AI", e);
        }
    }

    private static String extractTextContent(JsonNode root, String rawFallback) {
        JsonNode choices = root.path("choices");
        if (choices.isArray() && !choices.isEmpty()) {
            return choices.get(0).path("message").path("content").asString("");
        }
        JsonNode content = root.path("content");
        if (content.isArray() && !content.isEmpty()) {
            return content.get(0).path("text").asString("");
        }
        return rawFallback;
    }

    private static String stripCodeFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private static RecommendationItem parseItem(JsonNode node, RecommendationMode mode, Set<Integer> validCandidateIds) {
        String title = limitText(node.path("title").asString("").trim(), 100);
        String reason = limitText(node.path("reason").asString("").trim(), 300);
        if (title.isEmpty() || reason.isEmpty()) {
            return null;
        }

        Integer placeId = null;
        if (mode == RecommendationMode.FROM_COLLECTION) {
            JsonNode idNode = node.path("placeId");
            if (!idNode.isIntegralNumber()) {
                return null;
            }
            int candidateId = idNode.asInt();
            if (!validCandidateIds.contains(candidateId)) {
                return null;
            }
            placeId = candidateId;
        }

        String rawQuery = node.path("searchQuery").isNull() ? "" : node.path("searchQuery").asString("").trim();
        String searchQuery = rawQuery.isEmpty() ? null : limitText(rawQuery, 100);
        return new RecommendationItem(placeId, title, reason, searchQuery);
    }

    private static String limitText(String text, int maxLen) {
        return text.length() <= maxLen ? text : text.substring(0, maxLen);
    }
}
