package domain;

import exception.ValidationException;

public class ShortVideo extends Video {
    private static final long MAX_SIZE_BYTES = 100L * 1024 * 1024; // 100 МБ

    public ShortVideo(String title, String description, int categoryId, int userId) {
        super(title, description, categoryId, userId);
    }

    @Override
    public boolean validate() throws ValidationException {
        super.validate();
        if (fileSizeBytes > MAX_SIZE_BYTES) {
            throw new ValidationException("Короткое видео не может превышать 100 МБ");
        }
        return true;
    }

    @Override
    public String toString() {
        return "[SHORT] " + super.toString();
    }
}