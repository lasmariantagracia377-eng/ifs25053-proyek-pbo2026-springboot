package org.delcom.ifs25053proyekpbo2026springboot.usecase;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Recommendation;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.QuotaExceededException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationContext;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationItem;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationRequest;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.RecommendationResult;
import org.delcom.ifs25053proyekpbo2026springboot.domain.model.TasteProfile;
import org.delcom.ifs25053proyekpbo2026springboot.domain.port.IRecommendationEngine;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IPlaceRepository;
import org.delcom.ifs25053proyekpbo2026springboot.domain.repository.IRecommendationRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Use case rekomendasi tempat makan berbasis AI dengan fallback rule-based dan kuota harian.
 */
public class RecommendationUseCase {

    public static final int MAX_RESULTS = 3;
    public static final int MAX_CANDIDATES = 25;

    private final IPlaceRepository places;
    private final IRecommendationRepository recommendations;
    private final IRecommendationEngine aiEngine;
    private final IRecommendationEngine fallbackEngine;
    private final Function<RecommendationContext, String> payloadPreviewer;
    private final Clock clock;
    private final int dailyQuota;

    public RecommendationUseCase(
            IPlaceRepository places,
            IRecommendationRepository recommendations,
            IRecommendationEngine aiEngine,
            IRecommendationEngine fallbackEngine,
            Function<RecommendationContext, String> payloadPreviewer,
            Clock clock,
            int dailyQuota
    ) {
        this.places = places;
        this.recommendations = recommendations;
        this.aiEngine = aiEngine;
        this.fallbackEngine = fallbackEngine;
        this.payloadPreviewer = payloadPreviewer;
        this.clock = clock;
        this.dailyQuota = Math.max(0, dailyQuota);
    }

    public RecommendationResult generate(int actorId, RecommendationRequest request) {
        RecommendationRequest validRequest = validateRequest(request);
        List<Place> userPlaces = places.findByUserId(actorId);
        int remaining = getRemainingQuota(actorId);

        if (validRequest.mode() == RecommendationMode.FROM_COLLECTION && userPlaces.isEmpty()) {
            return new RecommendationResult(
                    UUID.randomUUID().toString(),
                    RecommendationSource.RULE_BASED,
                    List.of(),
                    remaining,
                    "Belum ada catatan tempat makan. Tambahkan minimal satu tempat dulu."
            );
        }

        RecommendationContext context = buildContext(userPlaces, validRequest);
        RecommendationSource source;
        List<RecommendationItem> items;
        String notice = null;

        if (remaining <= 0) {
            source = RecommendationSource.RULE_BASED;
            items = fallbackEngine.recommend(context);
            notice = "Kuota rekomendasi AI hari ini sudah habis. Menampilkan hasil berdasarkan aturan lokal.";
        } else {
            try {
                items = aiEngine.recommend(context);
                source = RecommendationSource.AI;
            } catch (AiUnavailableException ex) {
                source = RecommendationSource.RULE_BASED;
                items = fallbackEngine.recommend(context);
                notice = "Layanan AI sedang tidak tersedia (" + ex.getMessage() + "). Menampilkan hasil berdasarkan aturan lokal.";
            }
        }

        String generationId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now(clock);
        saveItems(actorId, generationId, validRequest.mode(), source, items, now);
        int updatedRemaining = source == RecommendationSource.AI ? Math.max(0, remaining - 1) : remaining;
        return new RecommendationResult(generationId, source, items, updatedRemaining, notice);
    }

    public RecommendationResult generateStrictAi(int actorId, RecommendationRequest request) {
        RecommendationRequest validRequest = validateRequest(request);
        int remaining = getRemainingQuota(actorId);
        if (remaining <= 0) {
            throw new QuotaExceededException("Kuota rekomendasi AI harian sudah habis");
        }
        RecommendationContext context = buildContext(places.findByUserId(actorId), validRequest);
        List<RecommendationItem> items = aiEngine.recommend(context);
        String generationId = UUID.randomUUID().toString();
        saveItems(actorId, generationId, validRequest.mode(), RecommendationSource.AI, items, LocalDateTime.now(clock));
        return new RecommendationResult(generationId, RecommendationSource.AI, items, remaining - 1, null);
    }

    public String previewAiPayload(int actorId, RecommendationRequest request) {
        RecommendationRequest validRequest = validateRequest(request);
        RecommendationContext context = buildContext(places.findByUserId(actorId), validRequest);
        return payloadPreviewer.apply(context);
    }

    public List<Recommendation> getHistory(int actorId, int limit) {
        return recommendations.findByUserId(actorId).stream()
                .limit(Math.max(1, limit))
                .toList();
    }

    public int getRemainingQuota(int actorId) {
        LocalDateTime startOfDay = LocalDate.now(clock).atStartOfDay();
        long used = recommendations.countAiGenerationsSince(actorId, startOfDay);
        return Math.max(0, dailyQuota - (int) used);
    }

    private void saveItems(
            int actorId,
            String generationId,
            RecommendationMode mode,
            RecommendationSource source,
            List<RecommendationItem> items,
            LocalDateTime now
    ) {
        for (RecommendationItem item : items) {
            recommendations.save(new Recommendation(
                    0,
                    actorId,
                    generationId,
                    mode,
                    source,
                    item.placeId(),
                    item.title(),
                    item.reason(),
                    item.searchQuery(),
                    now
            ));
        }
    }

    private static RecommendationRequest validateRequest(RecommendationRequest request) {
        if (request == null || request.mode() == null || request.occasion() == null) {
            throw new ValidationException("Mode dan situasi makan wajib dipilih");
        }
        if (request.maxBudget() != null && request.maxBudget() <= 0) {
            throw new ValidationException("Batas anggaran harus lebih dari Rp 0");
        }
        String note = request.extraNote() == null ? null : request.extraNote().trim();
        if (note != null && note.length() > 200) {
            throw new ValidationException("Catatan tambahan maksimal 200 karakter");
        }
        String area = request.area() == null || request.area().isBlank() ? null : request.area().trim();
        return new RecommendationRequest(request.mode(), request.occasion(), request.maxBudget(), area, note);
    }

    private static RecommendationContext buildContext(List<Place> userPlaces, RecommendationRequest request) {
        TasteProfile profile = buildTasteProfile(userPlaces);
        List<Place> candidates = request.mode() == RecommendationMode.FROM_COLLECTION
                ? selectCandidates(userPlaces, request)
                : List.of();
        return new RecommendationContext(request.mode(), request, candidates, profile, MAX_RESULTS);
    }

    private static List<Place> selectCandidates(List<Place> userPlaces, RecommendationRequest request) {
        return userPlaces.stream()
                .sorted(Comparator
                        .comparingInt((Place p) -> candidateScore(p, request)).reversed()
                        .thenComparing(Place::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(MAX_CANDIDATES)
                .toList();
    }

    private static int candidateScore(Place place, RecommendationRequest request) {
        int score = 0;
        if (request.occasion().preferredCategories().contains(place.category())) {
            score += 3;
        }
        if (request.maxBudget() != null && place.avgPrice() != null && place.avgPrice() <= request.maxBudget()) {
            score += 2;
        }
        if (request.area() != null && place.area() != null
                && place.area().toLowerCase().contains(request.area().toLowerCase())) {
            score += 2;
        }
        if (place.favorite()) {
            score += 2;
        }
        if (place.rating() != null && place.rating() >= 4) {
            score += 2;
        }
        return score;
    }

    private static TasteProfile buildTasteProfile(List<Place> userPlaces) {
        List<Place> visited = userPlaces.stream()
                .filter(p -> p.status() == PlaceStatus.VISITED)
                .toList();
        long totalVisited = visited.size();

        Map<PlaceCategory, Long> catFreq = new EnumMap<>(PlaceCategory.class);
        Map<PlaceCategory, Integer> catRatingSum = new EnumMap<>(PlaceCategory.class);
        Map<PlaceCategory, Long> catRatingCount = new EnumMap<>(PlaceCategory.class);
        for (Place place : visited) {
            catFreq.merge(place.category(), 1L, Long::sum);
            if (place.rating() != null) {
                catRatingSum.merge(place.category(), place.rating(), Integer::sum);
                catRatingCount.merge(place.category(), 1L, Long::sum);
            }
        }

        List<PlaceCategory> topCategories = catFreq.entrySet().stream()
                .sorted(Map.Entry.<PlaceCategory, Long>comparingByValue().reversed())
                .limit(3)
                .map(Map.Entry::getKey)
                .toList();

        List<Long> spends = visited.stream()
                .map(Place::avgPrice)
                .filter(java.util.Objects::nonNull)
                .toList();
        Long avgSpend = spends.isEmpty()
                ? null
                : Math.round(spends.stream().mapToLong(Long::longValue).average().orElse(0.0));

        double avgRating = visited.stream()
                .map(Place::rating)
                .filter(java.util.Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);

        List<String> highlyRated = visited.stream()
                .filter(p -> p.rating() != null && p.rating() >= 4)
                .sorted(Comparator.comparing(Place::rating).reversed()
                        .thenComparing(Place::updatedAt, Comparator.reverseOrder()))
                .limit(5)
                .map(Place::name)
                .toList();

        List<PlaceCategory> lowRated = catRatingSum.entrySet().stream()
                .filter(e -> (double) e.getValue() / catRatingCount.get(e.getKey()) <= 2.5)
                .map(Map.Entry::getKey)
                .toList();

        return new TasteProfile(totalVisited, topCategories, avgSpend, avgRating, highlyRated, lowRated);
    }
}
