package org.delcom.ifs25053proyekpbo2026springboot.adapter.storage;

import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Penyimpanan file foto unggahan dengan validasi ekstensi, magic bytes, ukuran, dan anti path traversal.
 */
public class FileStorage {

    public static final int MAX_BYTES = 3 * 1024 * 1024;
    public static final String PUBLIC_PREFIX = "/uploads/";
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private final Path rootDir;

    public FileStorage(Path rootDir) {
        this.rootDir = rootDir.toAbsolutePath().normalize();
    }

    public Path rootDir() {
        return rootDir;
    }

    public String store(String originalFilename, byte[] data) {
        if (data == null || data.length == 0) {
            throw new ValidationException("File foto tidak boleh kosong");
        }
        if (data.length > MAX_BYTES) {
            throw new ValidationException("Ukuran foto maksimal 3 MB");
        }
        String ext = extractExtension(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new ValidationException("Format foto harus JPG, JPEG, PNG, atau WEBP");
        }
        if (!matchesMagicBytes(ext, data)) {
            throw new ValidationException("Isi file bukan gambar " + ext.toUpperCase(Locale.ROOT) + " yang valid");
        }

        String storedName = UUID.randomUUID() + "." + ext;
        Path target = resolve(storedName);
        writeFile(target, data);
        return PUBLIC_PREFIX + storedName;
    }

    public Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new ValidationException("Path file tidak valid");
        }
        String cleaned = relativePath.startsWith(PUBLIC_PREFIX)
                ? relativePath.substring(PUBLIC_PREFIX.length())
                : relativePath;
        Path resolved = rootDir.resolve(cleaned).normalize();
        if (!resolved.startsWith(rootDir) || resolved.equals(rootDir)) {
            throw new ValidationException("Path file tidak valid");
        }
        return resolved;
    }

    public void deleteQuietly(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (ValidationException | IOException ignored) {
            // Penghapusan berkas lama bersifat best-effort
        }
    }

    void writeFile(Path target, byte[] data) {
        try {
            Files.createDirectories(rootDir);
            Files.write(target, data);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menyimpan file foto", e);
        }
    }

    private static String extractExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matchesMagicBytes(String ext, byte[] data) {
        return switch (ext) {
            case "jpg", "jpeg" -> hasMagic(data, 0, 0xFF, 0xD8, 0xFF);
            case "png" -> hasMagic(data, 0, 0x89, 0x50, 0x4E, 0x47);
            default -> hasMagic(data, 0, 'R', 'I', 'F', 'F')
                    && hasMagic(data, 8, 'W', 'E', 'B', 'P');
        };
    }

    private static boolean hasMagic(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((data[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
