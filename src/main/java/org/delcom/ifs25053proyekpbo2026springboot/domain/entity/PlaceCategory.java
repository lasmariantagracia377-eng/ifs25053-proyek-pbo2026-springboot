package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

/**
 * Kategori tempat makan atau minuman.
 */
public enum PlaceCategory {
    WARUNG("Warung & Rumah Makan"),
    RESTORAN("Restoran"),
    KAFE("Kafe & Kopi"),
    KAKI_LIMA("Jajanan Kaki Lima"),
    BAKERY("Roti & Kue"),
    DESSERT("Dessert & Es"),
    MINUMAN("Minuman"),
    FAST_FOOD("Cepat Saji"),
    LAINNYA("Lainnya");

    private final String label;

    PlaceCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
