package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;

import java.util.List;

/**
 * Hasil generasi rekomendasi lengkap beserta sumber dan sisa kuota AI.
 */
public record RecommendationResult(
        String generationId,
        RecommendationSource source,
        List<RecommendationItem> items,
        int remainingQuota,
        String notice
) {
}
