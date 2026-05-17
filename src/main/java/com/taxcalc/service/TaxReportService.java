package com.taxcalc.service;

import com.taxcalc.model.TaxPayer;
import com.taxcalc.model.TaxSummary;
import com.taxcalc.util.AppLogger;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Сервіс генерації текстових та CSV-звітів про розраховані податки.
 * Файли зберігаються у поточній директорії або в переданому шляху.
 */
public class TaxReportService {

    private static final AppLogger log = AppLogger.getInstance();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String SEPARATOR = "-".repeat(80);

    // ── Текстовий звіт ────────────────────────────────────────────────────────

    /**
     * Генерує читабельний текстовий звіт і повертає його як рядок.
     *
     * @param payer     платник податків
     * @param summaries список розрахованих податкових зведень
     * @return текст звіту
     */
    public String generateTextReport(TaxPayer payer, List<TaxSummary> summaries) {
        StringBuilder sb = new StringBuilder();

        sb.append(SEPARATOR).append("\n");
        sb.append("       ЗВІТ ПРО ПОДАТКОВІ ЗОБОВ'ЯЗАННЯ ФІЗИЧНОЇ ОСОБИ\n");
        sb.append(SEPARATOR).append("\n");
        sb.append(String.format("Платник:   %s%n", payer.getFullName()));
        sb.append(String.format("ІПН:       %s%n", payer.getTaxId()));
        sb.append(String.format("Група:     %s%n", payer.getFopGroup().getDisplayName()));
        sb.append(String.format("Дітей:     %d%n", payer.getChildrenCount()));
        sb.append(String.format("Пільговик: %s%n", payer.isExempt() ? "Так" : "Ні"));
        sb.append(String.format("Дата:      %s%n", LocalDate.now().format(DATE_FMT)));
        sb.append(SEPARATOR).append("\n");

        sb.append(String.format("%-40s %12s %12s %12s %14s%n",
                "Тип доходу", "Сума доходу", "ПДФО", "ВЗ", "Всього податків"));
        sb.append(SEPARATOR).append("\n");

        double totalIncome   = 0;
        double totalPdfo     = 0;
        double totalMilitary = 0;

        for (TaxSummary s : summaries) {
            String name = truncate(s.getIncomeTypeName(), 38);
            sb.append(String.format("%-40s %12.2f %12.2f %12.2f %14.2f%n",
                    name,
                    s.getIncomeAmount(),
                    s.getIncomeTax(),
                    s.getMilitaryTax(),
                    s.getTotalTax()));
            totalIncome   += s.getIncomeAmount();
            totalPdfo     += s.getIncomeTax();
            totalMilitary += s.getMilitaryTax();
        }

        sb.append(SEPARATOR).append("\n");
        sb.append(String.format("%-40s %12.2f %12.2f %12.2f %14.2f%n",
                "РАЗОМ:",
                totalIncome, totalPdfo, totalMilitary, totalPdfo + totalMilitary));
        sb.append(String.format("%n%-40s %12.2f%n",
                "Чистий дохід (після податків):", totalIncome - totalPdfo - totalMilitary));
        sb.append(SEPARATOR).append("\n");

        return sb.toString();
    }

    /**
     * Зберігає текстовий звіт у файл.
     *
     * @param report  текст звіту
     * @param filePath шлях до файлу
     */
    public void saveTextReport(String report, Path filePath) {
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write(report);
            log.info("Текстовий звіт збережено: {}", filePath);
        } catch (IOException e) {
            log.error("Не вдалося зберегти текстовий звіт: " + e.getMessage(), e);
            throw new RuntimeException("Помилка збереження звіту: " + e.getMessage(), e);
        }
    }

    // ── CSV-звіт ──────────────────────────────────────────────────────────────

    /**
     * Генерує CSV-вміст звіту для відкриття у Excel/LibreOffice.
     *
     * @param payer     платник
     * @param summaries список зведень
     * @return рядок у форматі CSV (UTF-8 з BOM для коректного відкриття в Excel)
     */
    public String generateCsvReport(TaxPayer payer, List<TaxSummary> summaries) {
        StringBuilder sb = new StringBuilder();

        // BOM для Excel
        sb.append('\uFEFF');

        // Мета-інформація
        sb.append("Платник;").append(escapeCsv(payer.getFullName())).append("\n");
        sb.append("ІПН;").append(escapeCsv(payer.getTaxId())).append("\n");
        sb.append("Група;").append(escapeCsv(payer.getFopGroup().getDisplayName())).append("\n");
        sb.append("Дата;").append(LocalDate.now().format(DATE_FMT)).append("\n\n");

        // Заголовок таблиці
        sb.append("Тип доходу;Сума доходу;ПДФО;Військовий збір;Всього податків\n");

        double totalIncome = 0, totalPdfo = 0, totalMilitary = 0;

        for (TaxSummary s : summaries) {
            sb.append(escapeCsv(s.getIncomeTypeName())).append(";")
              .append(formatNum(s.getIncomeAmount())).append(";")
              .append(formatNum(s.getIncomeTax())).append(";")
              .append(formatNum(s.getMilitaryTax())).append(";")
              .append(formatNum(s.getTotalTax())).append("\n");

            totalIncome   += s.getIncomeAmount();
            totalPdfo     += s.getIncomeTax();
            totalMilitary += s.getMilitaryTax();
        }

        sb.append("\nРАЗОМ;")
          .append(formatNum(totalIncome)).append(";")
          .append(formatNum(totalPdfo)).append(";")
          .append(formatNum(totalMilitary)).append(";")
          .append(formatNum(totalPdfo + totalMilitary)).append("\n");

        sb.append("Чистий дохід;")
          .append(formatNum(totalIncome - totalPdfo - totalMilitary)).append("\n");

        return sb.toString();
    }

    /**
     * Зберігає CSV-звіт у файл.
     */
    public void saveCsvReport(String csvContent, Path filePath) {
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write(csvContent);
            log.info("CSV-звіт збережено: {}", filePath);
        } catch (IOException e) {
            log.error("Не вдалося зберегти CSV-звіт: " + e.getMessage(), e);
            throw new RuntimeException("Помилка збереження CSV: " + e.getMessage(), e);
        }
    }

    /**
     * Зручний метод: генерує і зберігає обидва формати одночасно.
     *
     * @param payer     платник
     * @param summaries список зведень
     * @param directory директорія для збереження файлів
     * @return масив шляхів [textFile, csvFile]
     */
    public Path[] saveAllReports(TaxPayer payer, List<TaxSummary> summaries, Path directory) {
        String timestamp = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String baseName  = "tax_report_" + sanitizeFilename(payer.getTaxId()) + "_" + timestamp;

        Path textPath = directory.resolve(baseName + ".txt");
        Path csvPath  = directory.resolve(baseName + ".csv");

        saveTextReport(generateTextReport(payer, summaries), textPath);
        saveCsvReport(generateCsvReport(payer, summaries), csvPath);

        return new Path[]{textPath, csvPath};
    }

    // ── Приватні утиліти ──────────────────────────────────────────────────────

    private String truncate(String str, int maxLen) {
        return str.length() <= maxLen ? str : str.substring(0, maxLen - 1) + "…";
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String formatNum(double value) {
        return String.format("%.2f", value).replace('.', ','); // крапка → кома для Excel
    }

    private String sanitizeFilename(String name) {
        return name.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    }
}
