package com.taxcalc.service;

import com.taxcalc.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaxReportServiceTest {

    private TaxReportService reportService;
    private TaxPayer payer;
    private List<TaxSummary> summaries;

    @BeforeEach
    void setUp() {
        reportService = new TaxReportService();
        payer = new TaxPayer("Іван Петренко", "1234567899", 2, false, FopGroup.NONE);

        SalaryIncome salary = new SalaryIncome(50_000, LocalDate.now(), "Зарплата", true);
        RoyaltyIncome royalty = new RoyaltyIncome(10_000, LocalDate.now(), "Роялті");

        summaries = List.of(
                new TaxSummary(salary,  salary.calculateTax(payer),   salary.calculateMilitaryTax(payer)),
                new TaxSummary(royalty, royalty.calculateTax(payer),  royalty.calculateMilitaryTax(payer))
        );
    }

    // ── Текстовий звіт ────────────────────────────────────────────────────────

    @Test
    void generateTextReport_containsPayerName() {
        String report = reportService.generateTextReport(payer, summaries);
        assertTrue(report.contains("Іван Петренко"));
    }

    @Test
    void generateTextReport_containsTaxId() {
        String report = reportService.generateTextReport(payer, summaries);
        assertTrue(report.contains("1234567899"));
    }

    @Test
    void generateTextReport_containsIncomeTypes() {
        String report = reportService.generateTextReport(payer, summaries);
        assertTrue(report.contains("Зарплата") || report.contains("основне"));
        assertTrue(report.contains("роялті") || report.contains("Роялті") || report.contains("авторська"));
    }

    @Test
    void generateTextReport_containsTotals() {
        String report = reportService.generateTextReport(payer, summaries);
        assertTrue(report.contains("РАЗОМ"));
        assertTrue(report.contains("Чистий дохід"));
    }

    @Test
    void generateTextReport_emptySummaries_stillValid() {
        String report = reportService.generateTextReport(payer, List.of());
        assertNotNull(report);
        assertTrue(report.contains("Іван Петренко"));
        assertTrue(report.contains("РАЗОМ"));
    }

    // ── CSV-звіт ──────────────────────────────────────────────────────────────

    @Test
    void generateCsvReport_containsBom() {
        String csv = reportService.generateCsvReport(payer, summaries);
        assertEquals('\uFEFF', csv.charAt(0));
    }

    @Test
    void generateCsvReport_containsHeaders() {
        String csv = reportService.generateCsvReport(payer, summaries);
        assertTrue(csv.contains("Тип доходу"));
        assertTrue(csv.contains("ПДФО"));
        assertTrue(csv.contains("Військовий збір"));
    }

    @Test
    void generateCsvReport_containsPayerInfo() {
        String csv = reportService.generateCsvReport(payer, summaries);
        assertTrue(csv.contains("Іван Петренко"));
        assertTrue(csv.contains("1234567899"));
    }

    @Test
    void generateCsvReport_usesCommaForDecimals() {
        String csv = reportService.generateCsvReport(payer, summaries);
        // Числа з комами (для Excel) — жодної крапки у числових полях після заголовку
        String dataSection = csv.substring(csv.indexOf("Тип доходу"));
        // Хоча б одне число з комою як десятковим роздільником
        assertTrue(dataSection.matches("[\\s\\S]*\\d,\\d{2}[\\s\\S]*"));
    }

    // ── Збереження файлів ─────────────────────────────────────────────────────

    @Test
    void saveTextReport_createsFile(@TempDir Path dir) throws Exception {
        String report = reportService.generateTextReport(payer, summaries);
        Path file = dir.resolve("test_report.txt");
        reportService.saveTextReport(report, file);
        assertTrue(Files.exists(file));
        assertTrue(Files.size(file) > 0);
    }

    @Test
    void saveCsvReport_createsFile(@TempDir Path dir) throws Exception {
        String csv = reportService.generateCsvReport(payer, summaries);
        Path file = dir.resolve("test_report.csv");
        reportService.saveCsvReport(csv, file);
        assertTrue(Files.exists(file));
    }

    @Test
    void saveAllReports_createsBothFiles(@TempDir Path dir) throws Exception {
        Path[] paths = reportService.saveAllReports(payer, summaries, dir);
        assertEquals(2, paths.length);
        assertTrue(Files.exists(paths[0]), "Текстовий звіт не знайдено");
        assertTrue(Files.exists(paths[1]), "CSV-звіт не знайдено");
    }

    @Test
    void saveTextReport_invalidPath_throwsRuntimeException() {
        String report = reportService.generateTextReport(payer, summaries);
        Path badPath = Path.of("/nonexistent/dir/report.txt");
        assertThrows(RuntimeException.class,
                () -> reportService.saveTextReport(report, badPath));
    }
}
