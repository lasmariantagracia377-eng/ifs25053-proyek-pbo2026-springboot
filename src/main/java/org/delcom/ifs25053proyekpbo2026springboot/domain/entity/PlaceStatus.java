package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

/**
 * Status kunjungan tempat makan.
 */
public enum PlaceStatus {
    WISHLIST("Ingin Dicoba"),
    VISITED("Sudah Dikunjungi");

    private final String label;

    PlaceStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
