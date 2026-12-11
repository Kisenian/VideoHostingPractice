package tests;

import org.junit.jupiter.api.Test;
import db.Database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {

    @Test
    void initSchemaShouldCreateTables() throws Exception {
        Database.initSchema();

        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement()) {

            ResultSet rs = st.executeQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' ORDER BY name");

            StringBuilder tables = new StringBuilder();
            while (rs.next()) {
                tables.append(rs.getString("name")).append(",");
            }

            assertTrue(tables.toString().contains("users,"));
            assertTrue(tables.toString().contains("categories,"));
            assertTrue(tables.toString().contains("videos,"));
            assertTrue(tables.toString().contains("comments,"));
        }
    }

    @Test
    void testUsersShouldExistAfterInit() throws Exception {
        Database.initSchema();

        try (Connection conn = Database.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            rs.next();
            assertTrue(rs.getInt(1) >= 2);
        }
    }
}