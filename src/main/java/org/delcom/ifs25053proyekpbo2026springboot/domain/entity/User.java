package org.delcom.ifs25053proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;

/**
 * Entitas pengguna JajanKu.
 */
public final class User {

    private final int id;
    private final String username;
    private String passwordHash;
    private String fullName;
    private final Role role;
    private String photoPath;

    public User(int id, String username, String passwordHash, String fullName, Role role, String photoPath) {
        this.id = id;
        this.username = requireUsername(username);
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new ValidationException("Hash password wajib diisi");
        }
        this.passwordHash = passwordHash;
        this.fullName = requireFullName(fullName);
        if (role == null) {
            throw new ValidationException("Role pengguna wajib dipilih");
        }
        this.role = role;
        this.photoPath = photoPath;
    }

    public User withId(int newId) {
        return new User(newId, username, passwordHash, fullName, role, photoPath);
    }

    public void changeFullName(String newFullName) {
        this.fullName = requireFullName(newFullName);
    }

    public void changePasswordHash(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new ValidationException("Hash password wajib diisi");
        }
        this.passwordHash = newPasswordHash;
    }

    public void changePhotoPath(String newPhotoPath) {
        this.photoPath = newPhotoPath;
    }

    public int id() {
        return id;
    }

    public String username() {
        return username;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public String fullName() {
        return fullName;
    }

    public Role role() {
        return role;
    }

    public String photoPath() {
        return photoPath;
    }

    private static String requireUsername(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException("Username wajib diisi");
        }
        String normalized = raw.trim().toLowerCase();
        if (normalized.length() < 3 || normalized.length() > 50) {
            throw new ValidationException("Username harus 3 sampai 50 karakter");
        }
        if (!normalized.matches("[a-z0-9_.-]+")) {
            throw new ValidationException("Username hanya boleh berisi huruf kecil, angka, titik, garis bawah, atau tanda hubung");
        }
        return normalized;
    }

    private static String requireFullName(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException("Nama lengkap wajib diisi");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 200) {
            throw new ValidationException("Nama lengkap maksimal 200 karakter");
        }
        return trimmed;
    }
}
