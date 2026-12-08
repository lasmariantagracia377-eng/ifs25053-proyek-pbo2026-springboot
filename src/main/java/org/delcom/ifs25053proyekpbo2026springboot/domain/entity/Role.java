package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

/**
 * Peran pengguna di dalam sistem.
 */
public enum Role {
    ADMIN("Admin"),
    USER("Pengguna");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
