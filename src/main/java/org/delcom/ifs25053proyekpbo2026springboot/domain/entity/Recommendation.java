package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

import java.time.LocalDateTime;

/**
 * Entitas hasil rekomendasi yang tersimpan di riwayat pengguna.
 */
public final class Recommendation {

    private final int id;
    private final int userId;
    private final String generationId;
    private final RecommendationMode mode;
    private final RecommendationSource source;
    private final Integer placeId;
    private final String title;
    private final String reason;
    private final String searchQuery;
    private final LocalDateTime createdAt;

    public Recommendation(
            int id,
            int userId,
            String generationId,
            RecommendationMode mode,
            RecommendationSource source,
            Integer placeId,
            String title,
            String reason,
            String searchQuery,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.generationId = generationId;
        this.mode = mode;
        this.source = source;
        this.placeId = placeId;
        this.title = title;
        this.reason = reason;
        this.searchQuery = searchQuery;
        this.createdAt = createdAt;
    }

    public Recommendation withId(int newId) {
        return new Recommendation(newId, userId, generationId, mode, source, placeId, title, reason, searchQuery, createdAt);
    }

    public int id() {
        return id;
    }

    public int userId() {
        return userId;
    }

    public String generationId() {
        return generationId;
    }

    public RecommendationMode mode() {
        return mode;
    }

    public RecommendationSource source() {
        return source;
    }

    public Integer placeId() {
        return placeId;
    }

    public String title() {
        return title;
    }

    public String reason() {
        return reason;
    }

    public String searchQuery() {
        return searchQuery;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }
}
