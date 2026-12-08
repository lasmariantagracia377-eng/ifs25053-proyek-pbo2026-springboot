package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

/**
 * Mode rekomendasi tempat makan.
 */
public enum RecommendationMode {
    FROM_COLLECTION("Dari Catatanku"),
    EXPLORE("Ide Baru");

    private final String label;

    RecommendationMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
