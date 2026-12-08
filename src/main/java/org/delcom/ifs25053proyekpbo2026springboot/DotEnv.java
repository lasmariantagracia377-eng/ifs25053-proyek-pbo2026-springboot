package org.delcom.ifs25053proyekpbo2026springboot;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Memuat pasangan kunci-nilai dari file .env ke System properties jika belum disetel.
 */
public final class DotEnv {

    private DotEnv() {
    }

    public static void load() {
        load(Path.of(".env"));
    }

    public static void load(Path path) {
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            for (String rawLine : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                applyLine(rawLine);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal membaca file .env: " + path, e);
        }
    }

    private static void applyLine(String rawLine) {
        String line = rawLine.trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }
        int eq = line.indexOf('=');
        if (eq <= 0) {
            return;
        }
        String key = line.substring(0, eq).trim();
        String val = unquote(line.substring(eq + 1).trim());
        if (System.getenv(key) == null && System.getProperty(key) == null) {
            System.setProperty(key, val);
        }
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && isQuoted(value, '"')) {
            return value.substring(1, value.length() - 1);
        }
        if (value.length() >= 2 && isQuoted(value, '\'')) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static boolean isQuoted(String value, char quote) {
        return value.charAt(0) == quote && value.charAt(value.length() - 1) == quote;
    }
}
