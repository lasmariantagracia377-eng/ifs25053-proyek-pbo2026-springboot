package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.Place;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.RecommendationSource;

import java.util.List;

/**
 * Hasil pembuatan data contoh tempat makan beserta sumber dan pesan status.
 */
public record SampleGenerationResult(
        List<Place> created,
        RecommendationSource source,
        String notice
) {
}
