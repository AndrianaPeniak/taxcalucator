package com.taxcalc.util;

import com.taxcalc.exception.InvalidIncomeException;
import com.taxcalc.model.TaxPayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Утиліта централізованої валідації вхідних даних.
 * Усі методи — статичні; клас не може бути інстанційований.
 */
public final class ValidationUtils {

    private ValidationUtils() {}

    // ── Валідація ІПН ─────────────────────────────────────────────────────────

    /**
     * Перевіряє коректність ІПН (10 цифр, контрольна цифра за алгоритмом ДПС).
     *
     * @param taxId рядок з ІПН
     * @return {@code true} — коректний ІПН
     */
    public static boolean isValidTaxId(String taxId) {
        if (taxId == null || !taxId.matches("\\d{10}")) return false;

        int[] digits = taxId.chars().map(c -> c - '0').toArray();

        // Контрольна цифра за алгоритмом ДПС України
        int[] weights = {-1, 5, 7, 9, 4, 6, 10, 5, 7};
        int sum = 0;
        for (int i = 0; i < 9; i++) {
            sum += weights[i] * digits[i];
        }
        int checkDigit = (sum % 11) % 10;
        return checkDigit == digits[9];
    }

    /**
     * Перевіряє ІПН і кидає {@link IllegalArgumentException} якщо він некоректний.
     */
    public static void requireValidTaxId(String taxId) {
        if (!isValidTaxId(taxId)) {
            throw new IllegalArgumentException(
                    "Некоректний ІПН: '" + taxId + "'. Очікується 10 цифр із правильною контрольною цифрою.");
        }
    }

    // ── Валідація сум ─────────────────────────────────────────────────────────

    /**
     * Перевіряє, що сума доходу є невід'ємним числом.
     */
    public static void requireNonNegativeAmount(double amount, String fieldName) {
        if (amount < 0) {
            throw new InvalidIncomeException(
                    "Поле '" + fieldName + "' не може бути від'ємним: " + amount);
        }
    }

    /**
     * Перевіряє, що сума доходу є додатним числом (> 0).
     */
    public static void requirePositiveAmount(double amount, String fieldName) {
        if (amount <= 0) {
            throw new InvalidIncomeException(
                    "Поле '" + fieldName + "' повинно бути більше нуля: " + amount);
        }
    }

    // ── Валідація платника ────────────────────────────────────────────────────

    /**
     * Збирає всі помилки валідації платника і повертає їх список.
     * Порожній список означає відсутність помилок.
     *
     * @param payer платник для перевірки
     * @return список повідомлень про помилки
     */
    public static List<String> validateTaxPayer(TaxPayer payer) {
        List<String> errors = new ArrayList<>();

        if (payer == null) {
            errors.add("Платник не може бути null.");
            return errors;
        }

        String name = payer.getFullName();
        if (name == null || name.isBlank()) {
            errors.add("ПІБ є обов'язковим.");
        } else if (name.trim().length() < 5) {
            errors.add("ПІБ занадто короткий (мінімум 5 символів).");
        }

        if (!isValidTaxId(payer.getTaxId())) {
            errors.add("Некоректний ІПН: очікується 10 цифр із правильною контрольною цифрою.");
        }

        if (payer.getChildrenCount() < 0) {
            errors.add("Кількість дітей не може бути від'ємною.");
        }

        if (payer.getFopGroup() == null) {
            errors.add("Група ФОП не може бути null.");
        }

        return errors;
    }

    /**
     * Аналог {@link #validateTaxPayer(TaxPayer)}, але кидає виняток при першій помилці.
     */
    public static void requireValidTaxPayer(TaxPayer payer) {
        List<String> errors = validateTaxPayer(payer);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("Помилки валідації платника:\n" + String.join("\n", errors));
        }
    }

    // ── Загальні утиліти ─────────────────────────────────────────────────────

    /**
     * Перевіряє, що рядок не є null і не порожній.
     */
    public static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Поле '" + fieldName + "' не може бути порожнім.");
        }
    }

    /**
     * Перевіряє, що значення знаходиться у заданому діапазоні [min, max].
     */
    public static void requireInRange(double value, double min, double max, String fieldName) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(
                    String.format("Поле '%s' повинно бути від %.2f до %.2f, отримано: %.2f",
                            fieldName, min, max, value));
        }
    }
}
