package org.delcom.ifs25053proyekpbo2026springboot.domain.model;

import org.delcom.ifs25053proyekpbo2026springboot.domain.entity.PlaceCategory;

/**
 * Jumlah tempat per kategori.
 */
public record CategoryStat(PlaceCategory category, long count) {
}
