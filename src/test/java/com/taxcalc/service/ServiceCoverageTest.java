package com.taxcalc.service;

import com.taxcalc.model.*;
import com.taxcalc.util.TaxConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Покриває гілки сервісів, що залишились непокритими.
 */
class ServiceCoverageTest {

    private TaxCalculatorService calcService;
    private TaxFilterAndSortService filterService;
    private TaxReportService reportService;
    private FopValidatorService fopValidator;

    @BeforeEach
    void setUp() {
        calcService   = new TaxCalculatorService();
        filterService = new TaxFilterAndSortService();
        reportService = new TaxReportService();
        fopValidator  = new FopValidatorService();
    }

    private TaxPayer payer(FopGroup group) {
        return new TaxPayer("Тест Платник", "1234567899", 0, false, group);
    }

    private TaxSummary summary(Income income, TaxPayer p) {
        return new TaxSummary(income, income.calculateTax(p), income.calculateMilitaryTax(p));
    }

    // ── TaxCalculatorService — FOP groups ─────────────────────────────────────

    @Test
    void calculateTaxes_fopGroup1_correctFixedTax() {
        TaxPayer fop1 = payer(FopGroup.GROUP_1);
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "ФОП", "62.01");
        List<TaxSummary> result = calcService.calculateTotalTaxes(fop1, List.of(inc));
        assertEquals(TaxConstants.FOP_GROUP_1_MONTHLY_RATE, result.get(0).getIncomeTax(), 0.01);
        assertEquals(0.0, result.get(0).getMilitaryTax(), 0.01);
    }

    @Test
    void calculateTaxes_fopGroup2_correctFixedTax() {
        TaxPayer fop2 = payer(FopGroup.GROUP_2);
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "ФОП", "62.01");
        List<TaxSummary> result = calcService.calculateTotalTaxes(fop2, List.of(inc));
        assertEquals(TaxConstants.FOP_GROUP_2_MONTHLY_RATE, result.get(0).getIncomeTax(), 0.01);
    }

    @Test
    void calculateTaxes_fopGroup3_percentageTax() {
        TaxPayer fop3 = payer(FopGroup.GROUP_3);
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "ФОП", "62.01");
        List<TaxSummary> result = calcService.calculateTotalTaxes(fop3, List.of(inc));
        assertEquals(100_000 * TaxConstants.FOP_GROUP_3_RATE, result.get(0).getIncomeTax(), 0.01);
        assertEquals(100_000 * TaxConstants.MILITARY_TAX_RATE, result.get(0).getMilitaryTax(), 0.01);
    }

    @Test
    void sumNetIncome_isGrossMinusTaxes() {
        TaxPayer p = payer(FopGroup.NONE);
        SalaryIncome salary = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        List<Income> incomes = List.of(salary);
        List<TaxSummary> summaries = calcService.calculateTotalTaxes(p, incomes);
        double net = calcService.sumNetIncome(p, incomes, summaries);
        assertEquals(50_000 - calcService.sumTotalTax(summaries), net, 0.01);
    }

    // ── TaxFilterAndSortService ───────────────────────────────────────────────

    @Test
    void findByIncomeAmountExceeding_returnsAboveThreshold() {
        TaxPayer p = payer(FopGroup.NONE);
        List<TaxSummary> list = List.of(
                summary(new SalaryIncome(5_000, LocalDate.now(), "a", true), p),
                summary(new SalaryIncome(50_000, LocalDate.now(), "b", true), p)
        );
        List<TaxSummary> result = filterService.findByIncomeAmountExceeding(list, 10_000);
        assertEquals(1, result.size());
        assertEquals(50_000, result.get(0).getIncomeAmount(), 0.01);
    }

    @Test
    void findByIncomeAmountExceeding_noneAbove_returnsEmpty() {
        TaxPayer p = payer(FopGroup.NONE);
        List<TaxSummary> list = List.of(
                summary(new SalaryIncome(1_000, LocalDate.now(), "a", true), p)
        );
        assertTrue(filterService.findByIncomeAmountExceeding(list, 100_000).isEmpty());
    }

    // ── TaxReportService ──────────────────────────────────────────────────────

    @Test
    void generateTextReport_withEmptySummaries_noException() {
        TaxPayer p = payer(FopGroup.GROUP_3);
        String report = reportService.generateTextReport(p, List.of());
        assertTrue(report.contains("РАЗОМ"));
        // Перевіряємо що звіт містить числові рядки (крапка або кома як десятковий роздільник)
        assertTrue(report.contains("0.00") || report.contains("0,00") || report.contains("0"));
    }

    @Test
    void generateCsvReport_withMultipleSummaries_hasSeparators() {
        TaxPayer p = payer(FopGroup.NONE);
        SalaryIncome salary = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        RoyaltyIncome royalty = new RoyaltyIncome(10_000, LocalDate.now(), "Роялті");
        List<TaxSummary> summaries = List.of(
                summary(salary, p), summary(royalty, p)
        );
        String csv = reportService.generateCsvReport(p, summaries);
        assertTrue(csv.contains(";"));
        assertTrue(csv.contains("РАЗОМ"));
    }

    @Test
    void saveCsvReport_invalidPath_throwsRuntimeException(@TempDir Path dir) {
        String csv = reportService.generateCsvReport(payer(FopGroup.NONE), List.of());
        assertThrows(RuntimeException.class,
                () -> reportService.saveCsvReport(csv, Path.of("/nonexistent/dir/x.csv")));
    }

    @Test
    void saveAllReports_createsBothFiles(@TempDir Path dir) throws Exception {
        TaxPayer p = payer(FopGroup.NONE);
        SalaryIncome salary = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        List<TaxSummary> summaries = List.of(summary(salary, p));
        Path[] paths = reportService.saveAllReports(p, summaries, dir);
        assertEquals(2, paths.length);
        assertTrue(paths[0].toFile().exists());
        assertTrue(paths[1].toFile().exists());
    }

    // ── FopValidatorService ───────────────────────────────────────────────────

    @Test
    void fopValidator_tobaccoProduction_forbidden() {
        assertFalse(fopValidator.isKvedAllowedForSimplifiedSystem("12.00"));
    }

    @Test
    void fopValidator_legalServices_forbidden() {
        assertFalse(fopValidator.isKvedAllowedForSimplifiedSystem("69.10"));
    }

    @Test
    void fopValidator_postal_forbidden() {
        assertFalse(fopValidator.isKvedAllowedForSimplifiedSystem("53.10"));
    }

    @Test
    void fopValidator_retail_allowed() {
        assertTrue(fopValidator.isKvedAllowedForSimplifiedSystem("47.11"));
    }

    @Test
    void fopValidator_education_allowed() {
        assertTrue(fopValidator.isKvedAllowedForSimplifiedSystem("85.59"));
    }
}
