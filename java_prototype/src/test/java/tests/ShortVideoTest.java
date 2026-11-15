package tests;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import domain.ShortVideo;
import exception.ValidationException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ShortVideoTest {

    @TempDir
    Path tempDir;

    @Test
    void shortVideoUnder100MBShouldPass() throws Exception {
        Path file = tempDir.resolve("1.mp4");
        Files.createFile(file);

        ShortVideo sv = new ShortVideo("Short", "desc", 1, 1);
        sv.setFilePath(file);
        sv.setFileSizeBytes(50L * 1024 * 1024); // 50 МБ

        assertDoesNotThrow(sv::validate);
    }

    @Test
    void shortVideoOver100MBShouldFail() throws Exception {
        Path file = tempDir.resolve("2.mp4");
        Files.createFile(file);

        ShortVideo sv = new ShortVideo("TooLong", "desc", 1, 1);
        sv.setFilePath(file);
        sv.setFileSizeBytes(150L * 1024 * 1024); // 150 МБ

        ValidationException ex = assertThrows(ValidationException.class, sv::validate);
        assertTrue(ex.getMessage().contains("100 МБ"));
    }
}