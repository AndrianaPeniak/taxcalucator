package com.taxcalc.service;

import java.util.Set;

/**
 * Перевіряє, чи дозволений КВЕД для спрощеної системи оподаткування.
 * Перелік заборонених видів діяльності — ст. 291.5 ПКУ.
 */
public class FopValidatorService {

    /**
     * Заборонені КВЕД для спрощеної системи (ст. 291.5 ПКУ).
     * Зберігаємо перші два рівні класифікатора (секції/класи), щоб
     * перевірка охоплювала всі підкласи.
     */
    private static final Set<String> FORBIDDEN_KVED_PREFIXES = Set.of(
            // Фінансова та страхова діяльність
            "64", "65", "66",
            // Видобування корисних копалин
            "05", "06", "07", "08", "09",
            // Виробництво та оптова торгівля підакцизними товарами
            "11", // виробництво напоїв
            "12", // виробництво тютюнових виробів
            "19", // виробництво коксу та нафтопродуктів
            // Організація азартних ігор
            "92",
            // Обмін валют (інша фінансова діяльність)
            "66.12",
            // Поштова та кур'єрська діяльність (виняток для 1-2 груп)
            "53",
            // Продаж предметів мистецтва, колекцій, антикваріату
            "47.79",
            // Діяльність у сфері права та бухгалтерського обліку
            "69"
    );

    /**
     * Перевіряє, чи дозволено КВЕД для спрощеної системи.
     *
     * @param kvedCode код КВЕД (наприклад, "62.01", "64.19")
     * @return {@code true} — дозволено; {@code false} — заборонено
     */
    public boolean isKvedAllowedForSimplifiedSystem(String kvedCode) {
        if (kvedCode == null || kvedCode.isBlank()) return true;

        String normalized = kvedCode.trim();

        // Точне збігання з забороненим кодом
        if (FORBIDDEN_KVED_PREFIXES.contains(normalized)) return false;

        // Перевірка за префіксом (перші два символи — секція/розділ)
        for (String forbidden : FORBIDDEN_KVED_PREFIXES) {
            if (normalized.startsWith(forbidden)) return false;
        }

        return true;
    }

    /**
     * Повертає множину заборонених кодів (для відображення в UI).
     */
    public Set<String> getForbiddenKvedPrefixes() {
        return FORBIDDEN_KVED_PREFIXES;
    }
}
