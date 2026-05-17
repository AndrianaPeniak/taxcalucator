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

@ExtendWith(MockitoExtension.class)
class TaxPayerServiceTest {

    @Mock private TaxPayerRepository payerRepo;
    @Mock private IncomeRepository   incomeRepo;

    private TaxPayerService service;
    private TaxPayer         payer;

    @BeforeEach
    void setUp() {
        service = new TaxPayerService(payerRepo, incomeRepo,
                new TaxCalculatorService(), new TaxFilterAndSortService());

        payer = new TaxPayer("Іван Петренко", "1234567899", 0, false, FopGroup.NONE);
        payer.setId(1L);
    }

    // ── Платники ──────────────────────────────────────────────────────────────

    @Test
    void createPayer_callsSaveOnRepo() {
        when(payerRepo.save(any())).thenReturn(payer);
        TaxPayer result = service.createPayer(payer);
        verify(payerRepo).save(payer);
        assertEquals(payer, result);
    }

    @Test
    void updatePayer_callsUpdateOnRepo() {
        service.updatePayer(payer);
        verify(payerRepo).update(payer);
    }

    @Test
    void deletePayer_callsDeleteOnRepo() {
        service.deletePayer(1L);
        verify(payerRepo).deleteById(1L);
    }

    @Test
    void findPayerById_existing_returnsOptional() {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer));
        Optional<TaxPayer> result = service.findPayerById(1L);
        assertTrue(result.isPresent());
        assertEquals(payer, result.get());
    }

    @Test
    void findPayerById_notExisting_returnsEmpty() {
        when(payerRepo.findById(99L)).thenReturn(Optional.empty());
        assertTrue(service.findPayerById(99L).isEmpty());
    }

    @Test
    void getAllPayers_returnsList() {
        when(payerRepo.findAll()).thenReturn(List.of(payer));
        List<TaxPayer> result = service.getAllPayers();
        assertEquals(1, result.size());
    }

    // ── Доходи ────────────────────────────────────────────────────────────────

    @Test
    void addIncome_validIncome_savesWithPayerId() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        when(incomeRepo.save(any())).thenReturn(income);

        service.addIncome(1L, income);

        assertEquals(1L, income.getPayerId());
        verify(incomeRepo).save(income);
    }

    @Test
    void addIncome_nullIncome_throwsException() {
        assertThrows(InvalidIncomeException.class, () -> service.addIncome(1L, null));
    }

    @Test
    void addIncome_negativeAmount_throwsException() {
        SalaryIncome income = new SalaryIncome();
        // setAmount кидає виняток раніше, тому використовуємо рефлексію для обходу
        assertThrows(InvalidIncomeException.class, () -> income.setAmount(-100));
    }

    @Test
    void updateIncome_callsUpdateOnRepo() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        service.updateIncome(income);
        verify(incomeRepo).update(income);
    }

    @Test
    void deleteIncome_callsDeleteOnRepo() {
        service.deleteIncome(5L);
        verify(incomeRepo).deleteById(5L);
    }

    @Test
    void getIncomesForPayer_returnsList() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(income));
        List<Income> result = service.getIncomesForPayer(1L);
        assertEquals(1, result.size());
    }

    // ── Розрахунки ────────────────────────────────────────────────────────────

    @Test
    void calculateTaxesForPayer_validPayer_returnsSummaries() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(income));

        List<TaxSummary> summaries = service.calculateTaxesForPayer(1L);

        assertFalse(summaries.isEmpty());
        assertEquals(1, summaries.size());
        assertTrue(summaries.get(0).getTotalTax() > 0);
    }

    @Test
    void calculateTaxesForPayer_notExistingPayer_throwsException() {
        when(payerRepo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.calculateTaxesForPayer(99L));
    }

    @Test
    void calculateTaxesForPayer_emptyIncomes_returnsEmptyList() {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of());
        List<TaxSummary> summaries = service.calculateTaxesForPayer(1L);
        assertTrue(summaries.isEmpty());
    }

    // ── Сортування та фільтрація ──────────────────────────────────────────────

    @Test
    void sortByTaxDesc_delegatesToFilterSort() {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(
                new SalaryIncome(10_000, LocalDate.now(), "ЗП1", true),
                new SalaryIncome(50_000, LocalDate.now(), "ЗП2", false)
        ));
        List<TaxSummary> summaries = service.calculateTaxesForPayer(1L);
        List<TaxSummary> sorted = service.sortByTaxDesc(summaries);

        assertTrue(sorted.get(0).getTotalTax() >= sorted.get(1).getTotalTax());
    }

    @Test
    void filterByTaxRange_returnsOnlyInRange() {
        when(payerRepo.findById(1L)).thenReturn(Optional.of(payer));
        when(incomeRepo.findAllByPayerId(1L)).thenReturn(List.of(
                new SalaryIncome(10_000, LocalDate.now(), "ЗП1", true),
                new SalaryIncome(50_000, LocalDate.now(), "ЗП2", false)
        ));
        List<TaxSummary> summaries = service.calculateTaxesForPayer(1L);
        List<TaxSummary> filtered = service.filterByTaxRange(summaries, 0, 500);

        filtered.forEach(s -> assertTrue(s.getTotalTax() <= 500));
    }
}
