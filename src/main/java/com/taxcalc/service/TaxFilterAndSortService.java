package com.taxcalc.service;

import com.taxcalc.model.TaxSummary;

import java.util.Comparator;
import java.util.List;

/**
 * Сервіс сортування та фільтрації розрахованих податкових зведень.
 */
public class TaxFilterAndSortService {

    /**
     * Повертає новий список, відсортований за загальною сумою податку
     * від найбільшого до найменшого.
     */
    public List<TaxSummary> sortTaxesByAmountDesc(List<TaxSummary> summaries) {
        return summaries.stream()
                .sorted(Comparator.comparingDouble(TaxSummary::getTotalTax).reversed())
                .toList();
    }

    /**
     * Повертає новий список, відсортований за загальною сумою податку
     * від найменшого до найбільшого.
     */
    public List<TaxSummary> sortTaxesByAmountAsc(List<TaxSummary> summaries) {
        return summaries.stream()
                .sorted(Comparator.comparingDouble(TaxSummary::getTotalTax))
                .toList();
    }

    /**
     * Фільтрує зведення, залишаючи тільки ті, де загальний податок
     * потрапляє у діапазон [{@code min}, {@code max}] включно.
     *
     * @param summaries вхідний список
     * @param min       мінімальна сума (включно)
     * @param max       максимальна сума (включно)
     * @return відфільтрований список
     */
    public List<TaxSummary> findTaxesByRange(List<TaxSummary> summaries, double min, double max) {
        if (min > max) throw new IllegalArgumentException("min не може перевищувати max");
        return summaries.stream()
                .filter(s -> s.getTotalTax() >= min && s.getTotalTax() <= max)
                .toList();
    }

    /**
     * Фільтрує зведення, залишаючи тільки ті, де сума доходу
     * перевищує задане порогове значення.
     *
     * @param summaries вхідний список
     * @param threshold порогова сума доходу
     * @return відфільтрований список
     */
    public List<TaxSummary> findByIncomeAmountExceeding(List<TaxSummary> summaries, double threshold) {
        return summaries.stream()
                .filter(s -> s.getIncomeAmount() > threshold)
                .toList();
    }

    /**
     * Фільтрує за назвою типу доходу (часткова відповідність, без урахування регістру).
     */
    public List<TaxSummary> findByIncomeType(List<TaxSummary> summaries, String typeKeyword) {
        if (typeKeyword == null || typeKeyword.isBlank()) return summaries;
        String lower = typeKeyword.toLowerCase();
        return summaries.stream()
                .filter(s -> s.getIncomeTypeName().toLowerCase().contains(lower))
                .toList();
    }
}
