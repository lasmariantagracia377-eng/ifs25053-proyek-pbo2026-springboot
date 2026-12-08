package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

/**
 * Kelompok kisaran harga per orang (Rupiah).
 */
public enum PriceTier {
    HEMAT("Hemat (<= Rp 25.000)"),
    MENENGAH("Menengah (<= Rp 75.000)"),
    PREMIUM("Premium (> Rp 75.000)"),
    UNKNOWN("Belum ada harga");

    private final String label;

    PriceTier(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static PriceTier of(Long avgPrice) {
        if (avgPrice == null) {
            return UNKNOWN;
        }
        if (avgPrice <= 25_000L) {
            return HEMAT;
        }
        if (avgPrice <= 75_000L) {
            return MENENGAH;
        }
        return PREMIUM;
    }
}
