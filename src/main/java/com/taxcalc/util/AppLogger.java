package com.taxcalc.util;

import com.taxcalc.exception.DatabaseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Централізований логгер застосунку.
 * Використовує SLF4J + Logback (конфігурація у logback.xml).
 * При критичних помилках автоматично надсилає email адміністратору.
 */
public final class AppLogger {

    private static final AppLogger INSTANCE = new AppLogger();
    private final Logger logger = LoggerFactory.getLogger("TaxCalculator");
    private final EmailService emailService = new EmailService();

    private AppLogger() {}

    public static AppLogger getInstance() {
        return INSTANCE;
    }

    // ── Звичайні рівні ────────────────────────────────────────────────────────

    public void info(String message) {
        logger.info(message);
    }

    public void warn(String message) {
        logger.warn(message);
    }

    public void debug(String message) {
        logger.debug(message);
    }

    public void debug(String template, Object... args) {
        logger.debug(template, args);
    }

    /**
     * Логування помилки без надсилання email.
     */
    public void error(String message, Throwable cause) {
        logger.error(message, cause);
    }

    // ── Критичні помилки (з email-сповіщенням) ───────────────────────────────

    /**
     * Критична помилка: записує до логу та надсилає email адміністратору.
     * Використовувати для: відсутності БД, невідновних виключень.
     *
     * @param message опис помилки
     * @param cause   першопричина (може бути null)
     */
    public void critical(String message, Throwable cause) {
        logger.error("[CRITICAL] " + message, cause);
        String body = buildEmailBody(message, cause);
        emailService.sendErrorEmail("КРИТИЧНА ПОМИЛКА у TaxCalculator", body);
    }

    public void criticalDatabaseError(Throwable cause) {
        critical("Відсутнє з'єднання з базою даних або БД пошкоджена.", cause);
    }

    // ── Зручні перевантаження ─────────────────────────────────────────────────

    public void info(String template, Object... args) {
        logger.info(template, args);
    }

    public void warn(String template, Object... args) {
        logger.warn(template, args);
    }

    public void error(String message) {
        logger.error(message);
    }

    // ── Приватні методи ────────────────────────────────────────────────────────

    private String buildEmailBody(String message, Throwable cause) {
        StringBuilder sb = new StringBuilder();
        sb.append("Час: ").append(java.time.LocalDateTime.now()).append("\n");
        sb.append("Повідомлення: ").append(message).append("\n");
        if (cause != null) {
            sb.append("Тип виключення: ").append(cause.getClass().getName()).append("\n");
            sb.append("Деталі: ").append(cause.getMessage()).append("\n");
            sb.append("Stack trace:\n");
            for (StackTraceElement el : cause.getStackTrace()) {
                sb.append("  at ").append(el).append("\n");
            }
        }
        return sb.toString();
    }
}
