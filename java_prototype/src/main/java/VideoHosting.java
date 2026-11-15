import domain.*;
import service.*;
import db.Database;

import java.nio.file.*;
import java.sql.*;
import java.util.*;


public class VideoHosting {

    private final FileStorage storage = new FileStorage(Paths.get("storage"));
    private User currentUser;

    public void start() throws SQLException {
        Database.initSchema();
        Scanner sc = new Scanner(System.in, "UTF-8");
        currentUser = loginUser(sc);
        if (currentUser == null) return;

        System.out.println("\nВы вошли как: " + currentUser.getUsername());

        while (true) {
            printMenu();
            String choice = sc.nextLine().trim();
            try {
                if (!handleChoice(choice, sc)) return;
            } catch (Exception e) {
                System.out.println("[Ошибка] " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println("\n--- МЕНЮ ---");
        System.out.println("1. Загрузить видео");
        System.out.println("2. Загрузить короткое видео (ShortVideo)");
        System.out.println("3. Список всех видео");
        System.out.println("4. Поиск видео");
        System.out.println("5. Смотреть видео");
        System.out.println("6. Оставить комментарий");
        System.out.println("7. Удалить видео");
        System.out.println("0. Выход");
    }

    private boolean handleChoice(String choice, Scanner sc) throws Exception {
        switch (choice) {
            case "1":
                uploadVideo(sc, false);
                break;
            case "2":
                uploadVideo(sc, true);
                break;
            case "3":
                listAll();
                break;
            case "4":
                search(sc);
                break;
            case "5":
                watch(sc);
                break;
            case "6":
                comment(sc);
                break;
            case "7":
                deleteVideo(sc);
                break;
            case "0":
                System.out.println("До свидания!");
                return false;
            default:
                System.out.println("Неверный выбор");
                break;
        }
        return true;
    }

    private User loginUser(Scanner sc) {
        System.out.println("=== VideoHost Java Prototype ===");
        System.out.println("Выберите пользователя:");
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, username FROM users")) {
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                User u = new User(rs.getInt("id"), rs.getString("username"));
                users.add(u);
                System.out.println("  " + u);
            }
            System.out.print("Ваш выбор (ID): ");
            int id = Integer.parseInt(sc.nextLine().trim());
            return users.stream().filter(u -> u.getId() == id).findFirst().orElse(null);
        } catch (Exception e) {
            System.out.println("[Ошибка входа] " + e.getMessage());
            return null;
        }
    }

    private void uploadVideo(Scanner sc, boolean shortMode) throws Exception {
        System.out.print("Название: ");
        String title = sc.nextLine();
        System.out.print("Описание: ");
        String desc = sc.nextLine();

        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name FROM categories")) {
            System.out.println("Категории:");
            while (rs.next())
                System.out.println("  " + rs.getInt("id") + ". " + rs.getString("name"));
        }
        System.out.print("ID категории: ");
        int catId = Integer.parseInt(sc.nextLine().trim());
        System.out.print("Путь к файлу: ");
        Path path = Paths.get(sc.nextLine().trim());

        Video video = shortMode
                ? new ShortVideo(title, desc, catId, currentUser.getId())
                : new Video(title, desc, catId, currentUser.getId());

        VideoFile file = new VideoFile(path);
        file.validate();

        int newId;
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(id), 0) + 1 FROM videos")) {
            rs.next();
            newId = rs.getInt(1);
        }
        Path storedPath = storage.store(file, newId);

        video.setFilePath(storedPath);
        video.setFileSizeBytes(file.getSize());

        video.validate();

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO videos (title, description, category_id, user_id, views, " +
                             "file_path, file_size_bytes, upload_date) VALUES (?, ?, ?, ?, 0, ?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, video.getTitle());
            ps.setString(2, video.getDescription());
            ps.setInt(3, video.getCategoryId());
            ps.setInt(4, video.getUserId());
            ps.setString(5, video.getFilePath().toString());
            ps.setLong(6, video.getFileSizeBytes());
            ps.setString(7, video.getUploadDate().toString());
            ps.executeUpdate();
        }
        video.setId(newId);
        System.out.println("[Успех] Видео загружено: " + video.getFilePath() +
                (shortMode ? " (как короткое)" : ""));
    }

    private void listAll() throws SQLException {
        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, title, views, upload_date FROM videos ORDER BY upload_date DESC")) {
            System.out.println("\n--- Все видео ---");
            boolean empty = true;
            while (rs.next()) {
                empty = false;
                System.out.printf("[ID: %d] %s | Просмотров: %d | Загружено: %s%n",
                        rs.getInt("id"), rs.getString("title"),
                        rs.getInt("views"), rs.getString("upload_date"));
            }
            if (empty) System.out.println("Видео пока нет.");
        }
    }

    private void search(Scanner sc) throws SQLException {
        System.out.print("Ключевое слово: ");
        String kw = sc.nextLine().trim();
        System.out.print("Номер страницы (Enter = 1): ");
        String p = sc.nextLine().trim();
        int page = p.isEmpty() ? 1 : Integer.parseInt(p);
        if (page < 1) { System.out.println("[Ошибка] Номер страницы должен быть > 0"); return; }

        String pattern = "%" + kw.toLowerCase() + "%";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT id, title, views, category_id FROM videos " +
                             "WHERE LOWER(title) LIKE ? OR LOWER(description) LIKE ? " +
                             "ORDER BY views DESC")) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                List<String> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(String.format("[ID: %d] %s | Просмотров: %d | Категория: %d",
                            rs.getInt("id"), rs.getString("title"),
                            rs.getInt("views"), rs.getInt("category_id")));
                }
                if (rows.isEmpty()) { System.out.println("Ничего не найдено."); return; }
                int pageSize = 5;
                int totalPages = (rows.size() - 1) / pageSize + 1;
                if (page > totalPages) {
                    System.out.println("Страница " + page + " вне диапазона. Всего: " + totalPages);
                    return;
                }
                System.out.println("\n--- Страница " + page + " из " + totalPages + " ---");
                for (int i = (page - 1) * pageSize; i < Math.min(page * pageSize, rows.size()); i++)
                    System.out.println(rows.get(i));
                System.out.println("Всего найдено: " + rows.size());
            }
        }
    }

    private void watch(Scanner sc) throws Exception {
        System.out.print("ID видео: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        Video video = loadVideo(id);
        if (video == null) { System.out.println("[Ошибка] Видео не найдено"); return; }
        video.play();
    }

    private void comment(Scanner sc) throws Exception {
        System.out.print("ID видео: ");
        int id = Integer.parseInt(sc.nextLine().trim());
        System.out.print("Текст комментария: ");
        String text = sc.nextLine().trim();
        if (text.isEmpty()) { System.out.println("[Ошибка] Пустой комментарий"); return; }

        Video video = loadVideo(id);
        if (video == null) { System.out.println("[Ошибка] Видео не найдено"); return; }
        video.addComment(currentUser, text);
    }

    private Video loadVideo(int id) throws SQLException {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM videos WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Video v = new Video(
                        rs.getString("title"), rs.getString("description"),
                        rs.getInt("category_id"), rs.getInt("user_id"));
                v.setId(rs.getInt("id"));
                v.setViews(rs.getInt("views"));
                v.setFilePath(Paths.get(rs.getString("file_path")));
                v.setFileSizeBytes(rs.getLong("file_size_bytes"));
                return v;
            }
        }
    }

    private void deleteVideo(Scanner sc) throws Exception {
        System.out.print("ID видео для удаления: ");
        int id = Integer.parseInt(sc.nextLine().trim());

        Video video = loadVideo(id);
        if (video == null) {
            System.out.println("[Ошибка] Видео с таким ID не найдено");
            return;
        }

        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM videos WHERE id = ?")) {
            ps.setInt(1, id);
            int rowsAffected = ps.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("[Успех] Запись о видео удалена из базы данных.");
            }
        }

        if (video.getFilePath() != null && Files.exists(video.getFilePath())) {
            Files.delete(video.getFilePath());
            System.out.println("[Успех] Файл удалён из хранилища: " + video.getFilePath());
        } else {
            System.out.println("[Предупреждение] Физический файл не найден в хранилище.");
        }
    }
}