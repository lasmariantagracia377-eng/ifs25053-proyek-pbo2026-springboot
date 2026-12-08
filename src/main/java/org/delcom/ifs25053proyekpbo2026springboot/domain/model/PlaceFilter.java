package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceStatus;
import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PriceTier;

/**
 * Kriteria penyaringan daftar tempat makan. Semua field bersifat opsional.
 */
public record PlaceFilter(
        String keyword,
        PlaceStatus status,
        PlaceCategory category,
        PriceTier tier,
        Integer minRating,
        boolean favoriteOnly
) {
    public static PlaceFilter empty() {
        return new PlaceFilter(null, null, null, null, null, false);
    }
}
