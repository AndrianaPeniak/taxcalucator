package com.taxcalc.repository;

import com.taxcalc.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Інтеграційні тести репозиторію доходів з in-memory SQLite.
 */
class IncomeRepositoryImplTest {

    private IncomeRepositoryImpl  incomeRepo;
    private TaxPayerRepositoryImpl payerRepo;
    private TaxPayer savedPayer;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseConfig.setup();
        payerRepo  = new TaxPayerRepositoryImpl();
        incomeRepo = new IncomeRepositoryImpl();
        savedPayer = payerRepo.save(
                new TaxPayer("Тест Платник", "1234567899", 0, false, FopGroup.NONE));
    }

    private SalaryIncome makeSalary(double amount) {
        SalaryIncome inc = new SalaryIncome(amount, LocalDate.now(), "Зарплата", true);
        inc.setPayerId(savedPayer.getId());
        return inc;
    }

    private Income withPayer(Income income) {
        income.setPayerId(savedPayer.getId());
        return income;
    }

    // ── save ──────────────────────────────────────────────────────────────────

    @Test
    void save_salary_persistsAndAssignsId() {
        Income saved = incomeRepo.save(makeSalary(50_000));
        assertTrue(saved.getId() > 0);
    }

    @Test
    void save_allIncomeTypes_noExceptions() {
        List<Income> incomes = List.of(
                makeSalary(50_000),
                withPayer(new RoyaltyIncome(10_000, LocalDate.now(), "Роялті")),
                withPayer(new FinancialAidIncome(5_000, LocalDate.now(), "МД")),
                withPayer(new ForeignTransferIncome(20_000, LocalDate.now(), "Переказ", false)),
                withPayer(new GiftIncome(8_000, LocalDate.now(), "Подарунок",
                        GiftIncome.DonorRelation.OTHER_INDIVIDUAL)),
                withPayer(new FopIncome(100_000, LocalDate.now(), "ФОП", "62.01")),
                withPayer(new PropertySaleIncome(300_000, LocalDate.now(), "Нерухомість",
                        PropertySaleIncome.PropertyType.REAL_ESTATE, 1)),
                withPayer(new VehicleTax(LocalDate.now().getYear() - 2, 3_500,
                        LocalDate.now(), "Авто"))
        );
        for (Income income : incomes) {
            assertDoesNotThrow(() -> incomeRepo.save(income),
                    "Помилка збереження: " + income.getIncomeTypeName());
        }
    }

    // ── findById ──────────────────────────────────────────────────────────────

    @Test
    void findById_existing_returnsIncome() {
        Income saved = incomeRepo.save(makeSalary(50_000));
        Optional<Income> found = incomeRepo.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals(50_000, found.get().getAmount(), 0.01);
    }

    @Test
    void findById_notExisting_returnsEmpty() {
        assertTrue(incomeRepo.findById(9999L).isEmpty());
    }

    // ── update ────────────────────────────────────────────────────────────────

    @Test
    void update_changesAmount() {
        Income saved = incomeRepo.save(makeSalary(50_000));
        saved.setAmount(75_000);
        incomeRepo.update(saved);
        Income updated = incomeRepo.findById(saved.getId()).orElseThrow();
        assertEquals(75_000, updated.getAmount(), 0.01);
    }

    // ── deleteById ────────────────────────────────────────────────────────────

    @Test
    void deleteById_removesRecord() {
        Income saved = incomeRepo.save(makeSalary(50_000));
        incomeRepo.deleteById(saved.getId());
        assertTrue(incomeRepo.findById(saved.getId()).isEmpty());
    }

    // ── findAllByPayerId ──────────────────────────────────────────────────────

    @Test
    void findAllByPayerId_multipleIncomes_returnsAll() {
        incomeRepo.save(makeSalary(10_000));
        incomeRepo.save(makeSalary(20_000));
        incomeRepo.save(makeSalary(30_000));
        assertEquals(3, incomeRepo.findAllByPayerId(savedPayer.getId()).size());
    }

    @Test
    void findAllByPayerId_noIncomes_returnsEmpty() {
        assertTrue(incomeRepo.findAllByPayerId(savedPayer.getId()).isEmpty());
    }

    @Test
    void findAllByPayerId_onlyOwnPayerIncomes() {
        TaxPayer other = payerRepo.save(
                new TaxPayer("Інший", "3256789126", 0, false, FopGroup.NONE));

        incomeRepo.save(makeSalary(10_000));

        SalaryIncome otherIncome = new SalaryIncome(99_000, LocalDate.now(), "Чужа", true);
        otherIncome.setPayerId(other.getId());
        incomeRepo.save(otherIncome);

        List<Income> result = incomeRepo.findAllByPayerId(savedPayer.getId());
        assertEquals(1, result.size());
        assertEquals(10_000, result.get(0).getAmount(), 0.01);
    }

    // ── deleteAllByPayerId ────────────────────────────────────────────────────

    @Test
    void deleteAllByPayerId_removesAllForPayer() {
        incomeRepo.save(makeSalary(10_000));
        incomeRepo.save(makeSalary(20_000));
        incomeRepo.deleteAllByPayerId(savedPayer.getId());
        assertTrue(incomeRepo.findAllByPayerId(savedPayer.getId()).isEmpty());
    }

    // ── Каскадне видалення ────────────────────────────────────────────────────

    @Test
    void cascade_deletePayer_removesAllIncomes() {
        incomeRepo.save(makeSalary(10_000));
        incomeRepo.save(makeSalary(20_000));
        payerRepo.deleteById(savedPayer.getId());
        assertTrue(incomeRepo.findAllByPayerId(savedPayer.getId()).isEmpty());
    }
}
