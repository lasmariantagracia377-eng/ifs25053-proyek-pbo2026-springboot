package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;

import java.util.List;

/**
 * Ringkasan statistik koleksi tempat makan pengguna.
 */
public record PlaceStats(
        long total,
        long visited,
        long wishlist,
        long favorites,
        double avgRating,
        Long avgPrice,
        PlaceCategory topCategory,
        List<CategoryStat> categoryCounts
) {
}
