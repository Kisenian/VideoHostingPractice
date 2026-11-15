package domain;

import interfaces.Commentable;
import exception.ValidationException;

import java.awt.Desktop;
import java.net.URI;
import java.nio.file.*;
import java.sql.*;
import com.sun.net.httpserver.HttpServer;
import db.Database;

public class Video extends MediaItem implements Commentable {

    public Video(String title, String description, int categoryId, int userId) {
        super(title, description, categoryId, userId);
    }

    @Override
    public boolean validate() throws ValidationException {
        if (title == null || title.isBlank())
            throw new ValidationException("Название не может быть пустым");
        if (filePath == null || !Files.exists(filePath))
            throw new ValidationException("Файл видео не найден");
        if (fileSizeBytes <= 0)
            throw new ValidationException("Размер файла некорректен");
        return true;
    }

    @Override
    public void play() throws Exception {
        try (Connection conn = Database.getConnection()) {
            conn.createStatement().executeUpdate(
                    "UPDATE videos SET views = views + 1 WHERE id = " + id);
        }
        views++;
        launchBrowserPlayer();
    }

    @Override
    public void addComment(User user, String text) throws Exception {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO comments (video_id, user_id, text, created_at) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, id);
            ps.setInt(2, user.getId());
            ps.setString(3, text);
            ps.setString(4, java.time.LocalDateTime.now().toString());
            ps.executeUpdate();
        }
        System.out.println("[Успех] Комментарий добавлен к видео ID " + id);
    }

    protected void launchBrowserPlayer() throws Exception {
        String absPath = filePath.toAbsolutePath().toString().replace("\\", "/");

        String html = "<!DOCTYPE html>\n" +
                "<html lang=\"ru\">\n" +
                "<head>\n" +
                "  <meta charset=\"utf-8\">\n" +
                "  <title>" + title + "</title>\n" +
                "  <style>\n" +
                "    body { font-family: Arial, sans-serif; max-width: 960px; margin: 40px auto; padding: 0 20px; }\n" +
                "    video { width: 100%; max-width: 960px; background: #000; }\n" +
                "  </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "  <h1>" + title + "</h1>\n" +
                "  <video controls autoplay>\n" +
                "    <source src=\"file:///" + absPath + "\" type=\"video/mp4\">\n" +
                "    Ваш браузер не поддерживает воспроизведение видео.\n" +
                "  </video>\n" +
                "  <p>" + (description != null ? description : "") + "</p>\n" +
                "  <p><small>Просмотров: " + (views + 1) + "</small></p>\n" +
                "</body>\n" +
                "</html>";

        Path page = Paths.get("player.html").toAbsolutePath();
        java.nio.file.Files.writeString(page, html);

        System.out.println("HTML-страница создана: " + page);
        System.out.println("Откройте её в браузере вручную, если она не открылась автоматически.");

        try {
            Desktop.getDesktop().browse(page.toUri());
        } catch (Exception e) {
            System.out.println("[Предупреждение] Не удалось открыть браузер автоматически: " + e.getMessage());
        }
    }
}