package com.taxcalc.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Допоміжний клас для тестів — створює ізольовану in-memory SQLite БД.
 * Кожен виклик {@link #setup()} повертає свіже з'єднання з чистою схемою.
 */
public class TestDatabaseConfig {

    private static final String DDL_PAYERS = """
            CREATE TABLE IF NOT EXISTS tax_payers (
                id             INTEGER PRIMARY KEY AUTOINCREMENT,
                full_name      TEXT    NOT NULL,
                tax_id         TEXT    UNIQUE NOT NULL,
                children_count INTEGER DEFAULT 0,
                is_exempt      INTEGER DEFAULT 0,
                fop_group      TEXT    DEFAULT 'NONE'
            )
            """;

    private static final String DDL_INCOMES = """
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
            )
            """;

    private TestDatabaseConfig() {}

    /**
     * Створює in-memory SQLite з'єднання і підміняє його у синглтоні DatabaseConfig.
     * Повертає Connection для додаткових операцій у тесті.
     */
    public static Connection setup() throws Exception {
        Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute(DDL_PAYERS);
            st.execute(DDL_INCOMES);
        }
        // Підміна singleton-з'єднання через рефлексію (тільки для тестів)
        var dbConfig = DatabaseConfig.getInstance();
        var field = DatabaseConfig.class.getDeclaredField("connection");
        field.setAccessible(true);
        field.set(dbConfig, conn);
        return conn;
    }
}