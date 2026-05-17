package com.taxcalc.service;

import com.taxcalc.exception.InvalidIncomeException;
import com.taxcalc.model.Income;
import com.taxcalc.model.TaxPayer;
import com.taxcalc.model.TaxSummary;
import com.taxcalc.repository.IncomeRepository;
import com.taxcalc.repository.IncomeRepositoryImpl;
import com.taxcalc.repository.TaxPayerRepository;
import com.taxcalc.repository.TaxPayerRepositoryImpl;
import com.taxcalc.util.AppLogger;

import java.util.List;
import java.util.Optional;

/**
 * Фасад-сервіс, що об'єднує операції над платниками та їхніми доходами.
 * Контролер UI взаємодіє переважно з цим класом.
 */
public class TaxPayerService {

    private static final AppLogger log = AppLogger.getInstance();

    private final TaxPayerRepository payerRepo;
    private final IncomeRepository incomeRepo;
    private final TaxCalculatorService calculator;
    private final TaxFilterAndSortService filterSort;

    /** Конструктор для продакшн-використання. */
    public TaxPayerService() {
        this(new TaxPayerRepositoryImpl(), new IncomeRepositoryImpl(),
             new TaxCalculatorService(), new TaxFilterAndSortService());
    }

    /** Конструктор для тестів (DI). */
    public TaxPayerService(TaxPayerRepository payerRepo, IncomeRepository incomeRepo,
                           TaxCalculatorService calculator, TaxFilterAndSortService filterSort) {
        this.payerRepo   = payerRepo;
        this.incomeRepo  = incomeRepo;
        this.calculator  = calculator;
        this.filterSort  = filterSort;
    }

    // ── Платники ──────────────────────────────────────────────────────────────

    public TaxPayer createPayer(TaxPayer payer) {
        log.info("Створення платника: {}", payer.getFullName());
        return payerRepo.save(payer);
    }

    public void updatePayer(TaxPayer payer) {
        log.info("Оновлення платника id={}", payer.getId());
        payerRepo.update(payer);
    }

    public void deletePayer(long payerId) {
        log.info("Видалення платника id={}", payerId);
        payerRepo.deleteById(payerId);
    }

    public Optional<TaxPayer> findPayerById(long id) {
        return payerRepo.findById(id);
    }

    public List<TaxPayer> getAllPayers() {
        return payerRepo.findAll();
    }

    // ── Доходи ────────────────────────────────────────────────────────────────

    public Income addIncome(long payerId, Income income) {
        validateIncome(income);
        income.setPayerId(payerId);
        return incomeRepo.save(income);
    }

    public void updateIncome(Income income) {
        validateIncome(income);
        incomeRepo.update(income);
    }

    public void deleteIncome(long incomeId) {
        incomeRepo.deleteById(incomeId);
    }

    public List<Income> getIncomesForPayer(long payerId) {
        return incomeRepo.findAllByPayerId(payerId);
    }

    // ── Розрахунки ────────────────────────────────────────────────────────────

    /**
     * Розраховує та повертає зведення податків для обраного платника.
     */
    public List<TaxSummary> calculateTaxesForPayer(long payerId) {
        TaxPayer payer = payerRepo.findById(payerId)
                .orElseThrow(() -> new IllegalArgumentException("Платника id=" + payerId + " не знайдено."));
        List<Income> incomes = incomeRepo.findAllByPayerId(payerId);
        return calculator.calculateTotalTaxes(payer, incomes);
    }

    public List<TaxSummary> sortByTaxDesc(List<TaxSummary> summaries) {
        return filterSort.sortTaxesByAmountDesc(summaries);
    }

    public List<TaxSummary> sortByTaxAsc(List<TaxSummary> summaries) {
        return filterSort.sortTaxesByAmountAsc(summaries);
    }

    public List<TaxSummary> filterByTaxRange(List<TaxSummary> summaries, double min, double max) {
        return filterSort.findTaxesByRange(summaries, min, max);
    }

    public List<TaxSummary> filterByIncomeType(List<TaxSummary> summaries, String keyword) {
        return filterSort.findByIncomeType(summaries, keyword);
    }

    // ── Приватні ─────────────────────────────────────────────────────────────

    private void validateIncome(Income income) {
        if (income == null) throw new InvalidIncomeException("Дохід не може бути null.");
        if (income.getAmount() < 0) throw new InvalidIncomeException("Сума доходу не може бути від'ємною.");
    }
}
