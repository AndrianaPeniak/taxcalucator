package com.taxcalc.service;

import com.taxcalc.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaxFilterAndSortServiceTest {

    private TaxFilterAndSortService service;
    private TaxPayer payer;
    private List<TaxSummary> summaries;

    @BeforeEach
    void setUp() {
        service = new TaxFilterAndSortService();
        payer   = new TaxPayer("Тест", "1234567899", 0, false, FopGroup.NONE);

        // SalaryIncome.getIncomeTypeName() повертає "Заробітна плата (...)"
        // RoyaltyIncome.getIncomeTypeName() повертає "Авторська винагорода (роялті)"
        summaries = List.of(
                makeSummary(new SalaryIncome(10_000, LocalDate.now(), "ЗП основна", true)),
                makeSummary(new SalaryIncome(5_000,  LocalDate.now(), "ЗП сумісн.", false)),
                makeSummary(new RoyaltyIncome(50_000, LocalDate.now(), "Роялті")),
                makeSummary(new FinancialAidIncome(3_000, LocalDate.now(), "МД"))
        );
    }

    private TaxSummary makeSummary(Income income) {
        double tax = income.calculateTax(payer);
        double mil = income.calculateMilitaryTax(payer);
        return new TaxSummary(income, tax, mil);
    }

    // ── Сортування ────────────────────────────────────────────────────────────

    @Test
    void sortTaxesByAmountDesc_orderIsDescending() {
        List<TaxSummary> sorted = service.sortTaxesByAmountDesc(summaries);
        for (int i = 0; i < sorted.size() - 1; i++) {
            assertTrue(sorted.get(i).getTotalTax() >= sorted.get(i + 1).getTotalTax());
        }
    }

    @Test
    void sortTaxesByAmountAsc_orderIsAscending() {
        List<TaxSummary> sorted = service.sortTaxesByAmountAsc(summaries);
        for (int i = 0; i < sorted.size() - 1; i++) {
            assertTrue(sorted.get(i).getTotalTax() <= sorted.get(i + 1).getTotalTax());
        }
    }

    @Test
    void sort_doesNotModifyOriginalList() {
        List<TaxSummary> original = List.copyOf(summaries);
        service.sortTaxesByAmountDesc(summaries);
        assertEquals(original.size(), summaries.size());
    }

    // ── Фільтрація за діапазоном ──────────────────────────────────────────────

    @Test
    void findTaxesByRange_returnsOnlyInRange() {
        List<TaxSummary> result = service.findTaxesByRange(summaries, 0, 500);
        result.forEach(s -> {
            assertTrue(s.getTotalTax() >= 0);
            assertTrue(s.getTotalTax() <= 500);
        });
    }

    @Test
    void findTaxesByRange_wideRange_returnsAll() {
        List<TaxSummary> result = service.findTaxesByRange(summaries, 0, Double.MAX_VALUE);
        assertEquals(summaries.size(), result.size());
    }

    @Test
    void findTaxesByRange_noMatch_returnsEmpty() {
        List<TaxSummary> result = service.findTaxesByRange(summaries, 999_999, 1_000_000);
        assertTrue(result.isEmpty());
    }

    @Test
    void findTaxesByRange_minGreaterThanMax_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.findTaxesByRange(summaries, 1000, 500));
    }

    // ── Фільтрація за типом ───────────────────────────────────────────────────

    @Test
    void findByIncomeType_keyword_returnsMatching() {
        // SalaryIncome.getIncomeTypeName() = "Заробітна плата (...)" — шукаємо "Заробітна"
        List<TaxSummary> result = service.findByIncomeType(summaries, "Заробітна");
        assertFalse(result.isEmpty());
        result.forEach(s ->
                assertTrue(s.getIncomeTypeName().toLowerCase().contains("заробітна")));
    }

    @Test
    void findByIncomeType_salarySubstring_returnsBothSalaries() {
        List<TaxSummary> result = service.findByIncomeType(summaries, "Заробітна плата");
        assertEquals(2, result.size());
    }

    @Test
    void findByIncomeType_royalty_returnsRoyalty() {
        List<TaxSummary> result = service.findByIncomeType(summaries, "роялті");
        assertFalse(result.isEmpty());
        result.forEach(s ->
                assertTrue(s.getIncomeTypeName().toLowerCase().contains("роялті")));
    }

    @Test
    void findByIncomeType_caseInsensitive_works() {
        // "ЗАРОБІТНА" має знайти "Заробітна плата"
        List<TaxSummary> result = service.findByIncomeType(summaries, "ЗАРОБІТНА");
        assertFalse(result.isEmpty());
    }

    @Test
    void findByIncomeType_nullKeyword_returnsAll() {
        List<TaxSummary> result = service.findByIncomeType(summaries, null);
        assertEquals(summaries.size(), result.size());
    }

    @Test
    void findByIncomeType_blankKeyword_returnsAll() {
        List<TaxSummary> result = service.findByIncomeType(summaries, "   ");
        assertEquals(summaries.size(), result.size());
    }

    @Test
    void findByIncomeType_noMatch_returnsEmpty() {
        List<TaxSummary> result = service.findByIncomeType(summaries, "НесправжнійТип");
        assertTrue(result.isEmpty());
    }

    @Test
    void findByIncomeAmountExceeding_filtersCorrectly() {
        List<TaxSummary> result = service.findByIncomeAmountExceeding(summaries, 10_000);
        result.forEach(s -> assertTrue(s.getIncomeAmount() > 10_000));
    }
}
