package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Penyusun payload prompt AI yang hanya menyertakan data kuliner tanpa informasi sensitif pengguna.
 */
public class PromptBuilder {

    private final ObjectMapper objectMapper;

    public PromptBuilder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String buildSystemPrompt() {
        return """
                Kamu adalah asisten kuliner JajanKu berbahasa Indonesia.
                Balas HANYA dengan JSON valid tanpa markdown atau teks tambahan, berformat:
                {"items":[{"placeId":number|null,"title":"string","reason":"string","searchQuery":"string|null"}]}
                Aturan:
                - Mode FROM_COLLECTION: pilih 1-3 tempat terbaik dari candidates dan wajib isi placeId sesuai id kandidat.
                - Mode EXPLORE: isi 3 ide tempat/hidangan baru, placeId harus null, isi searchQuery singkat.
                - title maksimal 100 karakter, reason maksimal 300 karakter, searchQuery maksimal 100 karakter.
                """;
    }

    public String buildUserPrompt(RecommendationContext context) {
        Map<String, Object> payload = buildSanitizedPayload(context);
        return "Berikan rekomendasi makan berdasarkan data berikut:\n" + objectMapper.writeValueAsString(payload);
    }

    public String buildPreviewText(RecommendationContext context) {
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(buildSanitizedPayload(context));
    }

    private Map<String, Object> buildSanitizedPayload(RecommendationContext context) {
        Map<String, Object> reqMap = new LinkedHashMap<>();
        reqMap.put("mode", context.mode().name());
        reqMap.put("occasion", context.request().occasion().label());
        reqMap.put("maxBudget", context.request().maxBudget());
        reqMap.put("area", context.request().area());
        reqMap.put("extraNote", context.request().extraNote());
        reqMap.put("maxResults", context.maxResults());

        Map<String, Object> profileMap = new LinkedHashMap<>();
        profileMap.put("totalVisited", context.profile().totalVisited());
        profileMap.put("topCategories", context.profile().topCategories().stream().map(PlaceCategory::label).toList());
        profileMap.put("avgSpend", context.profile().avgSpend());
        profileMap.put("avgRating", context.profile().avgRating());
        profileMap.put("highlyRatedNames", context.profile().highlyRatedNames());
        profileMap.put("lowRatedCategories", context.profile().lowRatedCategories().stream().map(PlaceCategory::label).toList());

        List<Map<String, Object>> candidateList = context.candidates().stream()
                .map(this::sanitizePlace)
                .toList();

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("request", reqMap);
        root.put("tasteProfile", profileMap);
        root.put("candidates", candidateList);
        return root;
    }

    private Map<String, Object> sanitizePlace(Place p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", p.id());
        map.put("name", p.name());
        map.put("category", p.category().label());
        map.put("area", p.area());
        map.put("avgPrice", p.avgPrice());
        map.put("signatureDish", p.signatureDish());
        map.put("status", p.status().name());
        map.put("rating", p.rating());
        map.put("favorite", p.favorite());
        map.put("notes", truncate(p.notes(), 150));
        return map;
    }

    private static String truncate(String text, int maxLen) {
        if (text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen);
    }
}
