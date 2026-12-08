package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;

import java.util.List;

/**
 * Profil selera kuliner pengguna yang disusun dari catatan tempat miliknya.
 */
public record TasteProfile(
        long totalVisited,
        List<PlaceCategory> topCategories,
        Long avgSpend,
        double avgRating,
        List<String> highlyRatedNames,
        List<PlaceCategory> lowRatedCategories
) {
}
