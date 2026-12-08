package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationMode;

import java.util.List;

/**
 * Konteks lengkap yang diteruskan ke mesin rekomendasi.
 */
public record RecommendationContext(
        RecommendationMode mode,
        RecommendationRequest request,
        List<Place> candidates,
        TasteProfile profile,
        int maxResults
) {
}
