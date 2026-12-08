package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Situasi makan untuk konteks rekomendasi.
 */
public enum Occasion {
    SARAPAN("Sarapan", EnumSet.of(PlaceCategory.WARUNG, PlaceCategory.KAKI_LIMA, PlaceCategory.BAKERY, PlaceCategory.KAFE)),
    MAKAN_SIANG("Makan Siang", EnumSet.of(PlaceCategory.WARUNG, PlaceCategory.RESTORAN, PlaceCategory.FAST_FOOD, PlaceCategory.KAKI_LIMA)),
    MAKAN_MALAM("Makan Malam", EnumSet.of(PlaceCategory.RESTORAN, PlaceCategory.WARUNG, PlaceCategory.KAKI_LIMA)),
    NGEMIL("Ngemil", EnumSet.of(PlaceCategory.KAKI_LIMA, PlaceCategory.BAKERY, PlaceCategory.DESSERT, PlaceCategory.MINUMAN)),
    NONGKRONG("Nongkrong", EnumSet.of(PlaceCategory.KAFE, PlaceCategory.MINUMAN, PlaceCategory.DESSERT)),
    KENCAN("Kencan", EnumSet.of(PlaceCategory.RESTORAN, PlaceCategory.KAFE, PlaceCategory.DESSERT)),
    KELUARGA("Keluarga", EnumSet.of(PlaceCategory.RESTORAN, PlaceCategory.WARUNG, PlaceCategory.FAST_FOOD)),
    BEBAS("Bebas / Apa Saja", EnumSet.allOf(PlaceCategory.class));

    private final String label;
    private final Set<PlaceCategory> preferredCategories;

    Occasion(String label, Set<PlaceCategory> preferredCategories) {
        this.label = label;
        this.preferredCategories = Set.copyOf(preferredCategories);
    }

    public String label() {
        return label;
    }

    public Set<PlaceCategory> preferredCategories() {
        return preferredCategories;
    }
}
