package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

import java.util.Comparator;

/**
 * Opsi pengurutan daftar tempat makan. Nilai null selalu diletakkan di akhir.
 */
public enum SortOption {
    NEWEST("Terbaru", Comparator.comparing(Place::updatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Place::id, Comparator.reverseOrder())),
    OLDEST("Terlama", Comparator.comparing(Place::updatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Place::id)),
    NAME_ASC("Nama (A-Z)", Comparator.comparing(Place::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(Place::id)),
    RATING_DESC("Rating Tertinggi", Comparator.comparing(Place::rating, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Place::updatedAt, Comparator.nullsLast(Comparator.reverseOrder()))),
    PRICE_ASC("Harga Termurah", Comparator.comparing(Place::avgPrice, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Place::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))),
    PRICE_DESC("Harga Termahal", Comparator.comparing(Place::avgPrice, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Place::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))),
    FAVORITE_FIRST("Favorit Dulu", Comparator.comparing(Place::favorite, Comparator.reverseOrder())
            .thenComparing(Place::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())));

    private final String label;
    private final Comparator<Place> comparator;

    SortOption(String label, Comparator<Place> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String label() {
        return label;
    }

    public Comparator<Place> comparator() {
        return comparator;
    }
}
