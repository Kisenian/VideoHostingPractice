package domain;

import interfaces.Validatable;
import interfaces.Playable;
import java.nio.file.Path;
import java.time.LocalDate;

public abstract class MediaItem implements Validatable, Playable {
    protected int id;
    protected String title;
    protected String description;
    protected int categoryId;
    protected int userId;
    protected int views;
    protected Path filePath;
    protected long fileSizeBytes;
    protected LocalDate uploadDate;

    public MediaItem(String title, String description, int categoryId, int userId) {
        this.title = title;
        this.description = description;
        this.categoryId = categoryId;
        this.userId = userId;
        this.views = 0;
        this.uploadDate = LocalDate.now();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getCategoryId() { return categoryId; }
    public int getUserId() { return userId; }
    public int getViews() { return views; }
    public void setViews(int views) { this.views = views; }
    public Path getFilePath() { return filePath; }
    public void setFilePath(Path filePath) { this.filePath = filePath; }
    public long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    public LocalDate getUploadDate() { return uploadDate; }

    @Override
    public String toString() {
        return String.format("[ID: %d] %s | Просмотров: %d | Категория ID: %d",
                id, title, views, categoryId);
    }
}