package domain;

import java.time.LocalDateTime;

public class Comment {
    private final int id;
    private final int videoId;
    private final int userId;
    private final String text;
    private final LocalDateTime createdAt;

    public Comment(int id, int videoId, int userId, String text, LocalDateTime createdAt) {
        this.id = id;
        this.videoId = videoId;
        this.userId = userId;
        this.text = text;
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return String.format("[Комментарий #%d от пользователя %d] %s (%s)",
                id, userId, text, createdAt);
    }
}