package com.taxcalc.exception;

/**
 * Виняток для помилок роботи з базою даних.
 * Використовується репозиторіями для обгортання {@link java.sql.SQLException}.
 */
public class DatabaseException extends RuntimeException {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
