package com.taxcalc.controller;

import com.taxcalc.model.*;
import com.taxcalc.repository.IncomeRepository;
import com.taxcalc.repository.TaxPayerRepository;
import com.taxcalc.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Тести бізнес-логіки головного вікна через TaxPayerService (без JavaFX).
 * Перевіряємо повний E2E цикл: платник → дохід → розрахунок → фільтр.
 */
@ExtendWith(MockitoExtension.class)
class MainControllerLogicTest {

    @Mock private TaxPayerRepository payerRepo;
    @Mock private IncomeRepository   incomeRepo;

    private TaxPayerService service;
    private TaxCalculatorService calculator;
    private TaxFilterAndSortService filterSort;

    private TaxPayer payer;

    @BeforeEach
    void setUp() {
        calculator  = new TaxCalculatorService();
        filterSort  = new TaxFilterAndSortService();
        service     = new TaxPayerService(payerRepo, incomeRepo, calculator, filterSort);

        payer = new TaxPayer("Іван Петренко", "1234567899", 0, false, FopGroup.NONE);
        payer.setId(1L);
    }

    // ── Отримання списку платників ────────────────────────────────────────────

    @Test
    void getAllPayers_empty_returnsEmpty() {
        when(payerRepo.findAll()).thenReturn(List.of());
        assertTrue(service.getAllPayers().isEmpty());
        verify(payerRepo).findAll();
    }

    @Test
    void getAllPayers_withData_returnsList() {
        when(payerRepo.findAll()).thenReturn(List.of(payer));
        List<TaxPayer> result = service.getAllPayers();
        assertEquals(1, result.size());
        assertEquals("Іван Петренко", result.get(0).getFullName());
    }

    // ── Повний цикл розрахунку ────────────────────────────────────────────────

    @Test
    void calculateTaxes_salaryIncome_correctTotals() {
        SalaryIncome salary = new SalaryIncome(60_000, LocalDate.now(), "ЗП", true);
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(salary));

        List<TaxSummary> summaries = service.calculateTaxesForPayer(1L);

        assertFalse(summaries.isEmpty());
        assertTrue(summaries.get(0).getTotalTax() > 0);
        assertEquals(60_000, summaries.get(0).getIncomeAmount(), 0.01);
    }

    @Test
    void calculateTaxes_multipleIncomes_allCalculated() {
        List<Income> incomes = List.of(
                new SalaryIncome(50_000, LocalDate.now(), "ЗП", true),
                new RoyaltyIncome(10_000, LocalDate.now(), "Роялті"),
                new FinancialAidIncome(3_000, LocalDate.now(), "МД")
        );
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(incomes);

        List<TaxSummary> summaries = service.calculateTaxesForPayer(1L);
        assertEquals(3, summaries.size());
    }

    @Test
    void calculateTaxes_exemptPayer_allZero() {
        TaxPayer exempt = new TaxPayer("Пільговик", "3256789126", 0, true, FopGroup.NONE);
        exempt.setId(2L);
        when(payerRepo.findById(2L)).thenReturn(Optional.of(exempt));
        when(incomeRepo.findAllByPayerId(2L)).thenReturn(
                List.of(new SalaryIncome(100_000, LocalDate.now(), "ЗП", true)));

        List<TaxSummary> summaries = service.calculateTaxesForPayer(2L);
        summaries.forEach(s -> {
            assertEquals(0.0, s.getIncomeTax(),   0.01);
            assertEquals(0.0, s.getMilitaryTax(), 0.01);
        });
    }

    // ── Сортування ────────────────────────────────────────────────────────────

    @Test
    void sortByTaxDesc_largestFirst() {
        List<TaxSummary> summaries = buildSummaries(10_000, 50_000, 30_000);
        List<TaxSummary> sorted = service.sortByTaxDesc(summaries);

        for (int i = 0; i < sorted.size() - 1; i++) {
            assertTrue(sorted.get(i).getTotalTax() >= sorted.get(i + 1).getTotalTax());
        }
    }

    @Test
    void sortByTaxAsc_smallestFirst() {
        List<TaxSummary> summaries = buildSummaries(50_000, 10_000, 30_000);
        List<TaxSummary> sorted = service.sortByTaxAsc(summaries);

        for (int i = 0; i < sorted.size() - 1; i++) {
            assertTrue(sorted.get(i).getTotalTax() <= sorted.get(i + 1).getTotalTax());
        }
    }

    // ── Фільтрація ────────────────────────────────────────────────────────────

    @Test
    void filterByTaxRange_returnsOnlyMatching() {
        List<TaxSummary> summaries = buildSummaries(5_000, 50_000, 100_000);
        // Для 50_000 грн зарплати: ПДФО = 9000, ВЗ = 2500, разом = 11500
        List<TaxSummary> filtered = service.filterByTaxRange(summaries, 0, 5_000);
        filtered.forEach(s -> assertTrue(s.getTotalTax() <= 5_000));
    }

    @Test
    void filterByTaxRange_wideRange_returnsAll() {
        List<TaxSummary> summaries = buildSummaries(10_000, 50_000);
        List<TaxSummary> filtered = service.filterByTaxRange(summaries, 0, Double.MAX_VALUE);
        assertEquals(summaries.size(), filtered.size());
    }

    @Test
    void filterByTaxRange_noMatch_returnsEmpty() {
        List<TaxSummary> summaries = buildSummaries(50_000);
        List<TaxSummary> filtered = service.filterByTaxRange(summaries, 999_999, 1_000_000);
        assertTrue(filtered.isEmpty());
    }

    @Test
    void filterByIncomeType_matchesKeyword() {
        List<TaxSummary> summaries = buildSummaries(50_000);
        List<TaxSummary> filtered = service.filterByIncomeType(summaries, "Заробітна");
        assertFalse(filtered.isEmpty());
    }

    @Test
    void filterByIncomeType_noMatch_returnsEmpty() {
        List<TaxSummary> summaries = buildSummaries(50_000);
        List<TaxSummary> filtered = service.filterByIncomeType(summaries, "НесправжнійТип");
        assertTrue(filtered.isEmpty());
    }

    // ── CRUD платників ────────────────────────────────────────────────────────

    @Test
    void createPayer_callsSave() {
        when(payerRepo.save(any())).thenReturn(payer);
        service.createPayer(payer);
        verify(payerRepo).save(payer);
    }

    @Test
    void updatePayer_callsUpdate() {
        service.updatePayer(payer);
        verify(payerRepo).update(payer);
    }

    @Test
    void deletePayer_callsDelete() {
        service.deletePayer(1L);
        verify(payerRepo).deleteById(1L);
    }

    @Test
    void findPayerById_existing_returnsPresent() {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer));
        assertTrue(service.findPayerById(1L).isPresent());
    }

    @Test
    void findPayerById_missing_returnsEmpty() {
        when(payerRepo.findById(99L)).thenReturn(Optional.empty());
        assertTrue(service.findPayerById(99L).isEmpty());
    }

    // ── CRUD доходів ──────────────────────────────────────────────────────────

    @Test
    void addIncome_setsPayerId_andCallsSave() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        when(incomeRepo.save(any())).thenReturn(income);
        service.addIncome(1L, income);
        assertEquals(1L, income.getPayerId());
        verify(incomeRepo).save(income);
    }

    @Test
    void deleteIncome_callsDelete() {
        service.deleteIncome(5L);
        verify(incomeRepo).deleteById(5L);
    }

    @Test
    void getIncomesForPayer_returnsFromRepo() {
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(
                new SalaryIncome(50_000, LocalDate.now(), "ЗП", true)
        ));
        assertEquals(1, service.getIncomesForPayer(1L).size());
    }

    // ── Допоміжний метод ─────────────────────────────────────────────────────

    private List<TaxSummary> buildSummaries(double... amounts) {
        return java.util.Arrays.stream(amounts).mapToObj(amount -> {
            SalaryIncome inc = new SalaryIncome(amount, LocalDate.now(), "ЗП", true);
            return new TaxSummary(inc, inc.calculateTax(payer), inc.calculateMilitaryTax(payer));
        }).toList();
    }
}
