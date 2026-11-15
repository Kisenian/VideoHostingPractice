package db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;

public class Database {
    static {
        try {
            Path dbDir = Paths.get("db").toAbsolutePath();
            if (!Files.exists(dbDir)) {
                Files.createDirectories(dbDir);
                System.out.println("[Инфо] Создана папка для базы данных: " + dbDir);
            }
        } catch (Exception e) {
            throw new RuntimeException("Не удалось создать папку для базы данных: " + e.getMessage());
        }
    }

    private static final String URL = "jdbc:sqlite:" + Paths.get("db/videohosting.db").toAbsolutePath();

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void initSchema() throws SQLException {
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE)");
            st.execute("CREATE TABLE IF NOT EXISTS categories (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE)");
            st.execute("CREATE TABLE IF NOT EXISTS videos (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, " +
                    "description TEXT, category_id INTEGER NOT NULL, user_id INTEGER NOT NULL, " +
                    "views INTEGER DEFAULT 0, file_path TEXT, file_size_bytes INTEGER, " +
                    "upload_date TEXT, " +
                    "FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT, " +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT)");
            st.execute("CREATE TABLE IF NOT EXISTS comments (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, video_id INTEGER NOT NULL, " +
                    "user_id INTEGER NOT NULL, text TEXT NOT NULL, created_at TEXT, " +
                    "FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE, " +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT)");

            if (count(conn, "users") == 0) {
                st.executeUpdate("INSERT INTO users (username) VALUES ('Администратор'), ('Тестовый_Пользователь')");
            }
            if (count(conn, "categories") == 0) {
                st.executeUpdate("INSERT INTO categories (name) VALUES ('Образование'), ('Развлечения'), ('Технологии')");
            }
        }
    }

    private static int count(Connection conn, String table) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}