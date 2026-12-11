package tests;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import service.VideoFile;
import exception.ValidationException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class VideoFileTest {

    @TempDir
    Path tempDir;

    @Test
    void validMp4FileShouldPass() throws IOException, ValidationException {
        Path file = createTempFile("test.mp4", 1024 * 1024); // 1 МБ
        VideoFile vf = new VideoFile(file);
        assertTrue(vf.validate());
    }

    @Test
    void invalidExtensionShouldFail() throws IOException {
        Path file = createTempFile("test.txt", 1024);
        VideoFile vf = new VideoFile(file);
        ValidationException ex = assertThrows(ValidationException.class, vf::validate);
        assertTrue(ex.getMessage().contains("Недопустимый формат"));
    }

    @Test
    void emptyFileShouldFail() throws IOException {
        Path file = createTempFile("empty.mp4", 0);
        VideoFile vf = new VideoFile(file);
        ValidationException ex = assertThrows(ValidationException.class, vf::validate);
        assertEquals("Файл пуст", ex.getMessage());
    }

    @Test
    void oversizedFileShouldFail() throws IOException {
        Path file = tempDir.resolve("huge.mp4");
        try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(file.toFile(), "rw")) {
            raf.setLength(501L * 1024 * 1024);
        }
        VideoFile vf = new VideoFile(file);
        ValidationException ex = assertThrows(ValidationException.class, vf::validate);
        assertTrue(ex.getMessage().contains("превышает лимит 500 МБ"));
    }

    @Test
    void nonexistentFileShouldFail() {
        VideoFile vf = new VideoFile(Path.of("/nonexistent/video.mp4"));
        assertThrows(ValidationException.class, vf::validate);
    }

    private Path createTempFile(String name, long sizeBytes) throws IOException {
        Path file = tempDir.resolve(name);
        Files.createFile(file);
        if (sizeBytes > 0) {
            byte[] data = new byte[(int) Math.min(sizeBytes, 1024 * 1024)];
            Files.write(file, data);
        }
        return file;
    }
}