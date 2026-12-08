package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Occasion;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;

/**
 * Permintaan rekomendasi dari pengguna.
 */
public record RecommendationRequest(
        RecommendationMode mode,
        Occasion occasion,
        Long maxBudget,
        String area,
        String extraNote
) {
}
