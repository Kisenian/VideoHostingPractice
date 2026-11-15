package service;

import interfaces.Validatable;
import exception.ValidationException;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;

public class VideoFile implements Validatable {
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of(".mp4", ".mov", ".mkv", ".webm", ".avi");
    private static final long MAX_SIZE_BYTES = 500L * 1024 * 1024;

    private final Path sourcePath;

    public VideoFile(Path sourcePath) {
        this.sourcePath = sourcePath;
    }

    @Override
    public boolean validate() throws ValidationException {
        if (!Files.exists(sourcePath))
            throw new ValidationException("Файл не найден: " + sourcePath);

        String name = sourcePath.getFileName().toString().toLowerCase();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || !ALLOWED_EXTENSIONS.contains(name.substring(dot)))
            throw new ValidationException("Недопустимый формат. Разрешены: " + ALLOWED_EXTENSIONS);

        try {
            long size = Files.size(sourcePath);
            if (size == 0)
                throw new ValidationException("Файл пуст");
            if (size > MAX_SIZE_BYTES)
                throw new ValidationException("Размер " + (size / 1024 / 1024) + " МБ превышает лимит 500 МБ");
        } catch (IOException e) {
            throw new ValidationException("Не удалось прочитать файл: " + e.getMessage());
        }
        return true;
    }

    public Path getSourcePath() { return sourcePath; }
    public long getSize() throws IOException { return Files.size(sourcePath); }
    public String getExtension() {
        String name = sourcePath.getFileName().toString();
        return name.substring(name.lastIndexOf('.')).toLowerCase();
    }
}