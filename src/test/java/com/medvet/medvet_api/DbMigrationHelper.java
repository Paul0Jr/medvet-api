package com.medvet.medvet_api;

import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.SQLException;

public class DbMigrationHelper {

    @Test
    public void migrate() {
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        
        String url = dotenv.get("DATABASE_URL");
        if (url == null || url.isEmpty()) {
            url = System.getenv("DATABASE_URL");
        }
        if (url == null || url.isEmpty()) {
            url = "jdbc:postgresql://localhost:5432/medvet";
        }
        
        String username = dotenv.get("DATABASE_USERNAME");
        if (username == null || username.isEmpty()) {
            username = System.getenv("DATABASE_USERNAME");
        }
        
        String password = dotenv.get("DATABASE_PASSWORD");
        if (password == null || password.isEmpty()) {
            password = System.getenv("DATABASE_PASSWORD");
        }

        System.out.println("Connecting to: " + url + " with username: " + username);

        try (Connection conn = DriverManager.getConnection(url, username, password);
             Statement stmt = conn.createStatement()) {
            
            System.out.println("Connection successful. Dropping column description from table subject...");
            try {
                stmt.executeUpdate("ALTER TABLE subject DROP COLUMN description");
                System.out.println("Column description successfully dropped!");
            } catch (SQLException e) {
                System.out.println("SQLException while dropping column: " + e.getMessage());
                // Handle column not existing
                String msg = e.getMessage().toLowerCase();
                if (msg.contains("does not exist") || msg.contains("não existe") || msg.contains("não existe no banco de dados")) {
                    System.out.println("Column description already dropped or table subject does not have it. Ignoring error.");
                } else {
                    throw e;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Migration failed", e);
        }
    }
}
