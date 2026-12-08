package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

/**
 * Satu butir rekomendasi tempat atau ide hidangan.
 */
public record RecommendationItem(
        Integer placeId,
        String title,
        String reason,
        String searchQuery
) {
}
