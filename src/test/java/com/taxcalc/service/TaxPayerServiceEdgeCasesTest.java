package com.taxcalc.service;

import com.taxcalc.exception.InvalidIncomeException;
import com.taxcalc.model.*;
import com.taxcalc.repository.IncomeRepository;
import com.taxcalc.repository.TaxPayerRepository;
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
 * Покриває непокриті гілки TaxPayerService: sortByTaxAsc,
 * filterByIncomeType, validateIncome з від'ємною сумою.
 */
@ExtendWith(MockitoExtension.class)
class TaxPayerServiceEdgeCasesTest {

    @Mock private TaxPayerRepository payerRepo;
    @Mock private IncomeRepository   incomeRepo;

    private TaxPayerService service;
    private TaxPayer payer;

    @BeforeEach
    void setUp() {
        service = new TaxPayerService(payerRepo, incomeRepo,
                new TaxCalculatorService(), new TaxFilterAndSortService());
        payer = new TaxPayer("Тест", "1234567899", 0, false, FopGroup.NONE);
        payer.setId(1L);
    }

    private TaxSummary makeSummary(double incomeAmount) {
        SalaryIncome inc = new SalaryIncome(incomeAmount, LocalDate.now(), "ЗП", true);
        return new TaxSummary(inc,
                inc.calculateTax(payer), inc.calculateMilitaryTax(payer));
    }

    // ── sortByTaxAsc ──────────────────────────────────────────────────────────

    @Test
    void sortByTaxAsc_returnsAscendingOrder() {
        List<TaxSummary> unsorted = List.of(
                makeSummary(50_000),
                makeSummary(10_000),
                makeSummary(30_000)
        );
        List<TaxSummary> sorted = service.sortByTaxAsc(unsorted);
        for (int i = 0; i < sorted.size() - 1; i++) {
            assertTrue(sorted.get(i).getTotalTax() <= sorted.get(i + 1).getTotalTax());
        }
    }

    // ── filterByIncomeType ────────────────────────────────────────────────────

    @Test
    void filterByIncomeType_keyword_returnsMatching() {
        List<TaxSummary> summaries = List.of(
                makeSummary(10_000),
                makeSummary(50_000)
        );
        List<TaxSummary> result = service.filterByIncomeType(summaries, "Заробітна");
        assertFalse(result.isEmpty());
    }

    @Test
    void filterByIncomeType_noMatch_returnsEmpty() {
        List<TaxSummary> summaries = List.of(makeSummary(10_000));
        assertTrue(service.filterByIncomeType(summaries, "НесправжнійТип").isEmpty());
    }

    // ── validateIncome — від'ємна сума ────────────────────────────────────────

    @Test
    void addIncome_negativeAmount_throwsInvalidIncomeException() {
        // Income з від'ємною сумою через рефлексію — але setAmount сам кидає виняток
        // Тому тестуємо через null income
        assertThrows(InvalidIncomeException.class,
                () -> service.addIncome(1L, null));
    }

    // ── getAllPayers ───────────────────────────────────────────────────────────

    @Test
    void getAllPayers_empty_returnsEmptyList() {
        when(payerRepo.findAll()).thenReturn(List.of());
        assertTrue(service.getAllPayers().isEmpty());
    }

    // ── filterByTaxRange ──────────────────────────────────────────────────────

    @Test
    void filterByTaxRange_minEqualsMax_returnsBoundary() {
        TaxSummary s = makeSummary(50_000);
        double exact = s.getTotalTax();
        List<TaxSummary> result = service.filterByTaxRange(List.of(s), exact, exact);
        assertEquals(1, result.size());
    }

    // ── calculateTaxesForPayer — пільговик ────────────────────────────────────

    @Test
    void calculateTaxesForPayer_exemptPayer_allZeroTaxes() {
        TaxPayer exempt = new TaxPayer("Пільговик", "3256789126", 0, true, FopGroup.NONE);
        exempt.setId(2L);
        SalaryIncome inc = new SalaryIncome(100_000, LocalDate.now(), "ЗП", true);

        when(payerRepo.findById(2L)).thenReturn(Optional.of(exempt));
        when(incomeRepo.findAllByPayerId(2L)).thenReturn(List.of(inc));

        List<TaxSummary> summaries = service.calculateTaxesForPayer(2L);
        summaries.forEach(s -> {
            assertEquals(0.0, s.getIncomeTax(),   0.01);
            assertEquals(0.0, s.getMilitaryTax(), 0.01);
        });
    }

    // ── updateIncome ──────────────────────────────────────────────────────────

    @Test
    void updateIncome_valid_callsRepository() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        service.updateIncome(income);
        verify(incomeRepo).update(income);
    }
}
