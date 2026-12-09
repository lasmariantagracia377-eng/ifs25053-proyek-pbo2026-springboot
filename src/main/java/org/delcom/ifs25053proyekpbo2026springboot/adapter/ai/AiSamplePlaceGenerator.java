package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.PlaceDraft;
import org.delcom.ifs25053proyekpbo2026springboot.domain.port.ISamplePlaceGenerator;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Generator data contoh tempat makan menggunakan AI (OpenAI-compatible atau Anthropic).
 */
public class AiSamplePlaceGenerator implements ISamplePlaceGenerator {

    private static final String SYSTEM_PROMPT = """
            Kamu adalah asisten kuliner JajanKu berbahasa Indonesia.
            Balas HANYA dengan JSON valid tanpa teks tambahan, berformat:
            {"places":[{"name":"string","category":"WARUNG|RESTORAN|KAFE|KAKI_LIMA|BAKERY|DESSERT|MINUMAN|FAST_FOOD|LAINNYA","area":"string","avgPrice":number,"signatureDish":"string","notes":"string","status":"VISITED|WISHLIST","rating":number|null,"favorite":boolean}]}
            Aturan:
            - Buat tepat jumlah tempat makan Indonesia yang diminta, bervariasi antara VISITED dan WISHLIST.
            - Jika status WISHLIST maka rating wajib null; jika VISITED maka rating 1-5.
            - avgPrice antara 10000 sampai 150000.
            """;

    private final AiHttpTransport transport;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final String baseUrl;
    private final String apiKey;
    private final String model;

    public AiSamplePlaceGenerator(
            AiHttpTransport transport,
            ObjectMapper objectMapper,
            Clock clock,
            String baseUrl,
            String apiKey,
            String model
    ) {
        this.transport = transport;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public List<PlaceDraft> generateSamples(int count) {
        String userPrompt = "Buatkan " + count + " contoh tempat makan Indonesia yang realistis dan beragam untuk aplikasi JajanKu.";
        String raw = ClaudeRecommendationEngine.postCompletion(
                transport, objectMapper, baseUrl, apiKey, model, SYSTEM_PROMPT, userPrompt, 900);
        return parsePlaces(raw, count);
    }

    List<PlaceDraft> parsePlaces(String rawResponse, int count) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new AiUnavailableException("Respons AI untuk data contoh kosong");
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            String jsonText = AiResponseParser.extractTextContent(root, rawResponse);
            JsonNode payload = objectMapper.readTree(AiResponseParser.stripCodeFences(jsonText));
            JsonNode placesNode = payload.path("places");
            if (!placesNode.isArray()) {
                throw new AiUnavailableException("Format JSON data contoh AI tidak valid");
            }
            LocalDate today = LocalDate.now(clock);
            List<PlaceDraft> drafts = new ArrayList<>();
            for (JsonNode node : placesNode) {
                if (drafts.size() >= count) {
                    break;
                }
                PlaceDraft draft = parseDraft(node, today);
                if (draft != null) {
                    drafts.add(draft);
                }
            }
            if (drafts.isEmpty()) {
                throw new AiUnavailableException("AI tidak menghasilkan data contoh tempat makan");
            }
            return drafts;
        } catch (JacksonException e) {
            throw new AiUnavailableException("Gagal mengurai JSON data contoh AI", e);
        }
    }

    private static PlaceDraft parseDraft(JsonNode node, LocalDate today) {
        String name = AiResponseParser.limitText(node.path("name").asString("").trim(), 100);
        if (name.isEmpty()) {
            return null;
        }
        PlaceCategory category = parseCategory(node.path("category").asString(""));
        PlaceStatus status = "VISITED".equalsIgnoreCase(node.path("status").asString("").trim())
                ? PlaceStatus.VISITED
                : PlaceStatus.WISHLIST;
        Long avgPrice = parsePrice(node.path("avgPrice"));
        Integer rating = status == PlaceStatus.VISITED
                ? Math.clamp(node.path("rating").asInt(4), 1, 5)
                : null;
        LocalDate visitedAt = status == PlaceStatus.VISITED ? today : null;
        String area = blankToNull(AiResponseParser.limitText(node.path("area").asString("").trim(), 100));
        String signatureDish = blankToNull(AiResponseParser.limitText(node.path("signatureDish").asString("").trim(), 80));
        String notes = AiResponseParser.limitText(node.path("notes").asString("").trim(), 1000);
        boolean favorite = node.path("favorite").asBoolean(false);
        return new PlaceDraft(
                name, category, area, null, avgPrice, signatureDish, notes,
                status, rating, favorite, visitedAt, null, false);
    }

    private static PlaceCategory parseCategory(String raw) {
        try {
            return PlaceCategory.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return PlaceCategory.WARUNG;
        }
    }

    private static Long parsePrice(JsonNode priceNode) {
        if (!priceNode.isNumber()) {
            return null;
        }
        long val = priceNode.asLong();
        return val <= 0 ? null : Math.min(val, 10_000_000L);
    }

    private static String blankToNull(String value) {
        return value.isEmpty() ? null : value;
    }
}
