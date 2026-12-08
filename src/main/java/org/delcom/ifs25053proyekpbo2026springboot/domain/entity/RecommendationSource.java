package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

/**
 * Sumber generasi rekomendasi.
 */
public enum RecommendationSource {
    AI("AI"),
    RULE_BASED("Aturan Lokal");

    private final String label;

    RecommendationSource(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
