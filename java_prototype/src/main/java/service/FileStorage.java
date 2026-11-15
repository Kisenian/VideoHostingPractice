package service;

import java.io.IOException;
import java.nio.file.*;

public class FileStorage {
    private final Path storageDir;

    public FileStorage(Path storageDir) {
        this.storageDir = storageDir;
        try { Files.createDirectories(storageDir); }
        catch (IOException e) { throw new RuntimeException(e); }
    }

    public Path store(VideoFile file, int videoId) throws IOException {
        Path dest = storageDir.resolve(videoId + file.getExtension());
        Files.copy(file.getSourcePath(), dest, StandardCopyOption.REPLACE_EXISTING);
        return dest;
    }
}