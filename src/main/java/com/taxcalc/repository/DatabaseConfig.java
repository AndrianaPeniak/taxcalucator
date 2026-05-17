package com.taxcalc.repository;

import com.taxcalc.exception.DatabaseException;
import com.taxcalc.util.AppLogger;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Синглтон-конфігурація підключення до SQLite.
 * Виконує ініціалізацію схеми БД при першому запуску.
 */
public final class DatabaseConfig {

    private static final DatabaseConfig INSTANCE = new DatabaseConfig();
    private static final AppLogger log = AppLogger.getInstance();

    private Connection connection;
    private String dbUrl;

    private DatabaseConfig() {
        loadProperties();
    }

    public static DatabaseConfig getInstance() {
        return INSTANCE;
    }

    // ── Публічне API ─────────────────────────────────────────────────────────

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(dbUrl);
                // Обов'язково для SQLite: підтримка зовнішніх ключів
                try (Statement st = connection.createStatement()) {
                    st.execute("PRAGMA foreign_keys = ON");
                }
                log.info("Підключення до БД встановлено: {}", dbUrl);
            }
        } catch (SQLException e) {
            log.criticalDatabaseError(e);
            throw new DatabaseException("Не вдалося підключитися до БД: " + dbUrl, e);
        }
        return connection;
    }

    public void initializeDatabase() {
        String ddl = """
                PRAGMA foreign_keys = ON;

                CREATE TABLE IF NOT EXISTS tax_payers (
                    id             INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name      TEXT    NOT NULL,
                    tax_id         TEXT    UNIQUE NOT NULL,
                    children_count INTEGER DEFAULT 0,
                    is_exempt      INTEGER DEFAULT 0,
                    fop_group      TEXT    DEFAULT 'NONE'
                );

                CREATE TABLE IF NOT EXISTS incomes (
                    id           INTEGER PRIMARY KEY AUTOINCREMENT,
                    payer_id     INTEGER NOT NULL,
                    income_type  TEXT    NOT NULL,
                    amount       REAL    NOT NULL,
                    income_date  TEXT,
                    description  TEXT,
                    kved_code    TEXT,
                    vehicle_year INTEGER DEFAULT 0,
                    sale_number  INTEGER DEFAULT 1,
                    FOREIGN KEY (payer_id) REFERENCES tax_payers (id) ON DELETE CASCADE
                );
                """;

        try (Statement st = getConnection().createStatement()) {
            for (String stmt : ddl.split(";")) {
                String trimmed = stmt.strip();
                if (!trimmed.isBlank()) {
                    st.execute(trimmed);
                }
            }
            // Міграція: додаємо sale_number якщо таблиця вже існує без цієї колонки
            migrateAddSaleNumber(st);
            log.info("Схему БД ініціалізовано (або вже існує).");
        } catch (SQLException e) {
            log.criticalDatabaseError(e);
            throw new DatabaseException("Помилка ініціалізації схеми БД.", e);
        }
    }

    /**
     * Додає колонку sale_number до таблиці incomes якщо вона відсутня.
     * SQLite не підтримує IF NOT EXISTS для ALTER TABLE ADD COLUMN,
     * тому перевіряємо наявність через pragma table_info.
     */
    private void migrateAddSaleNumber(Statement st) throws SQLException {
        boolean hasSaleNumber = false;
        try (var rs = st.executeQuery("PRAGMA table_info(incomes)")) {
            while (rs.next()) {
                if ("sale_number".equals(rs.getString("name"))) {
                    hasSaleNumber = true;
                    break;
                }
            }
        }
        if (!hasSaleNumber) {
            st.execute("ALTER TABLE incomes ADD COLUMN sale_number INTEGER DEFAULT 1");
            log.info("Міграція БД: додано колонку sale_number до таблиці incomes.");
        }
    }

    public void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                log.info("Підключення до БД закрито.");
            } catch (SQLException e) {
                log.error("Помилка при закритті з'єднання з БД.", e);
            }
        }
    }

    // ── Приватні ─────────────────────────────────────────────────────────────

    private void loadProperties() {
        Properties props = new Properties();
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("app.properties")) {
            if (in != null) props.load(in);
        } catch (IOException e) {
            log.warn("Не вдалося завантажити app.properties, використовується БД за замовчуванням.");
        }
        this.dbUrl = props.getProperty("db.url", "jdbc:sqlite:taxcalc.db");
    }
}
