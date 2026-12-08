package org.delcom.ifs25053proyekpbo2026springboot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DotEnvTest {

    @Test
    void loadDefaultPathWhenAbsentDoesNotThrow() {
        DotEnv.load();
    }

    @Test
    void loadSkipsMissingFile(@TempDir Path tempDir) {
        DotEnv.load(tempDir.resolve("missing.env"));
        assertThat(System.getProperty("JAJANKU_MISSING_TEST")).isNull();
    }

    @Test
    void loadParsesCommentsBlankLinesQuotesAndPreservesExisting(@TempDir Path tempDir) throws Exception {
        String existingKey = "JAJANKU_EXISTING_PROP";
        System.setProperty(existingKey, "original");
        try {
            Path envFile = tempDir.resolve(".env");
            Files.writeString(envFile, """
                    
                    # komentar
                    INVALID_LINE
                    =NO_KEY
                    %s=overwritten
                    PATH=ignored_env
                    JAJANKU_PLAIN=nilai
                    JAJANKU_DOUBLE="nilai ganda"
                    JAJANKU_SINGLE='nilai tunggal'
                    JAJANKU_SHORT=a
                    JAJANKU_HALF_QUOTE="belum tutup
                    JAJANKU_HALF_SINGLE='belum tutup
                    """.formatted(existingKey));

            DotEnv.load(envFile);

            assertThat(System.getProperty(existingKey)).isEqualTo("original");
            assertThat(System.getProperty("JAJANKU_PLAIN")).isEqualTo("nilai");
            assertThat(System.getProperty("JAJANKU_DOUBLE")).isEqualTo("nilai ganda");
            assertThat(System.getProperty("JAJANKU_SINGLE")).isEqualTo("nilai tunggal");
            assertThat(System.getProperty("JAJANKU_SHORT")).isEqualTo("a");
            assertThat(System.getProperty("JAJANKU_HALF_QUOTE")).isEqualTo("\"belum tutup");
            assertThat(System.getProperty("JAJANKU_HALF_SINGLE")).isEqualTo("'belum tutup");
        } finally {
            System.clearProperty(existingKey);
            System.clearProperty("JAJANKU_PLAIN");
            System.clearProperty("JAJANKU_DOUBLE");
            System.clearProperty("JAJANKU_SINGLE");
            System.clearProperty("JAJANKU_SHORT");
            System.clearProperty("JAJANKU_HALF_QUOTE");
            System.clearProperty("JAJANKU_HALF_SINGLE");
        }
    }

    @Test
    void loadSkipsDirectoryAndThrowsOnInvalidUtf8(@TempDir Path tempDir) throws Exception {
        DotEnv.load(tempDir);

        Path invalidFile = tempDir.resolve("bad.env");
        Files.write(invalidFile, new byte[]{(byte) 0xFF, (byte) 0xFE, (byte) 0xFD});
        assertThatThrownBy(() -> DotEnv.load(invalidFile))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("Gagal membaca file .env");
    }
}
