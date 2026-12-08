package org.delcom.ifs25053proyekpbo2026springboot.adapter.storage;

import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageTest {

    private static final byte[] JPEG_BYTES = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
    private static final byte[] PNG_BYTES = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A};
    private static final byte[] WEBP_BYTES = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    @Test
    void storesResolvesAndDeletesValidImages(@TempDir Path tempDir) {
        FileStorage storage = new FileStorage(tempDir);
        assertThat(storage.rootDir()).isEqualTo(tempDir.toAbsolutePath().normalize());

        String jpg = storage.store("foto.JPEG", JPEG_BYTES);
        String png = storage.store("foto.png", PNG_BYTES);
        String webp = storage.store("foto.webp", WEBP_BYTES);

        assertThat(jpg).startsWith("/uploads/").endsWith(".jpeg");
        assertThat(png).startsWith("/uploads/").endsWith(".png");
        assertThat(webp).startsWith("/uploads/").endsWith(".webp");
        assertThat(Files.exists(storage.resolve(jpg))).isTrue();
        assertThat(Files.exists(storage.resolve(png.substring("/uploads/".length())))).isTrue();

        storage.deleteQuietly(jpg);
        assertThat(Files.exists(storage.resolve(jpg))).isFalse();
        storage.deleteQuietly(null);
        storage.deleteQuietly(" ");
        storage.deleteQuietly("../evil.png");
    }

    @Test
    void rejectsInvalidFilesMagicBytesAndPathTraversal(@TempDir Path tempDir) throws Exception {
        FileStorage storage = new FileStorage(tempDir);

        assertThatThrownBy(() -> storage.store("a.jpg", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("a.jpg", new byte[0])).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("a.jpg", new byte[FileStorage.MAX_BYTES + 1]))
                .isInstanceOf(ValidationException.class);

        assertThatThrownBy(() -> storage.store(null, JPEG_BYTES)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("noext", JPEG_BYTES)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("dot.", JPEG_BYTES)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("xss.svg", "<svg/>".getBytes())).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("xss.html", "<html/>".getBytes())).isInstanceOf(ValidationException.class);

        // Wrong magic bytes
        assertThatThrownBy(() -> storage.store("fake.jpg", new byte[]{1, 2, 3})).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("short.jpg", new byte[]{(byte) 0xFF})).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("fake.png", JPEG_BYTES)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("short.png", new byte[]{(byte) 0x89})).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("fake.webp", PNG_BYTES)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("short.webp", new byte[]{'R', 'I', 'F'})).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.store("badwebp.webp", new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'X', 'Y', 'Z', 'W'}))
                .isInstanceOf(ValidationException.class);

        // Path traversal / invalid resolve
        assertThatThrownBy(() -> storage.resolve(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.resolve(" ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.resolve(".")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> storage.resolve("../secret.txt")).isInstanceOf(ValidationException.class);

        // Force IOException in writeFile by making rootDir an existing regular file
        Path fileAsDir = tempDir.resolve("blocked");
        Files.writeString(fileAsDir, "x");
        FileStorage broken = new FileStorage(fileAsDir);
        assertThatThrownBy(() -> broken.writeFile(fileAsDir.resolve("out.jpg"), JPEG_BYTES))
                .isInstanceOf(UncheckedIOException.class);
    }
}
