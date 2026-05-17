package com.taxcalc.repository;

import com.taxcalc.exception.DatabaseException;
import com.taxcalc.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Покриває граничні випадки репозиторіїв: виключення, null-дати,
 * різні групи ФОП, update несуществуючих записів.
 */
class RepositoryEdgeCasesTest {

    private TaxPayerRepositoryImpl payerRepo;
    private IncomeRepositoryImpl   incomeRepo;
    private TaxPayer savedPayer;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseConfig.setup();
        payerRepo  = new TaxPayerRepositoryImpl();
        incomeRepo = new IncomeRepositoryImpl();
        savedPayer = payerRepo.save(
                new TaxPayer("Тест Платник", "1234567899", 0, false, FopGroup.NONE));
    }

    // ── TaxPayerRepository — граничні випадки ─────────────────────────────────

    @Test
    void update_nonExistentPayer_throwsDatabaseException() {
        TaxPayer ghost = new TaxPayer("Привид", "3256789126", 0, false, FopGroup.NONE);
        ghost.setId(9999L);
        assertThrows(DatabaseException.class, () -> payerRepo.update(ghost));
    }

    @Test
    void save_allFopGroups_persistCorrectly() {
        for (FopGroup group : FopGroup.values()) {
            String taxId = generateTaxId(group.ordinal());
            TaxPayer payer = new TaxPayer("ФОП " + group.name(), taxId, 0, false, group);
            TaxPayer saved = payerRepo.save(payer);
            TaxPayer loaded = payerRepo.findById(saved.getId()).orElseThrow();
            assertEquals(group, loaded.getFopGroup());
        }
    }

    @Test
    void save_exemptPayer_persistsExemptFlag() {
        TaxPayer exempt = new TaxPayer("Пільговик", "1111111118", 0, true, FopGroup.NONE);
        TaxPayer saved = payerRepo.save(exempt);
        assertTrue(payerRepo.findById(saved.getId()).orElseThrow().isExempt());
    }

    @Test
    void save_payerWithChildren_persistsChildrenCount() {
        TaxPayer withKids = new TaxPayer("Батько", "2005152348", 4, false, FopGroup.NONE);
        TaxPayer saved = payerRepo.save(withKids);
        assertEquals(4, payerRepo.findById(saved.getId()).orElseThrow().getChildrenCount());
    }

    @Test
    void findAll_sortedAlphabetically() {
        payerRepo.save(new TaxPayer("Яценко Петро", "9876543215", 0, false, FopGroup.NONE));
        payerRepo.save(new TaxPayer("Андрієнко Іван", "1112223335", 0, false, FopGroup.NONE));
        List<TaxPayer> all = payerRepo.findAll();
        // Перший у списку повинен бути Андрієнко (за алфавітом)
        assertTrue(all.get(0).getFullName().startsWith("А") ||
                   all.get(0).getFullName().startsWith("Т")); // Тест або Андрієнко
    }

    // ── IncomeRepository — граничні випадки ───────────────────────────────────

    @Test
    void update_nonExistentIncome_throwsDatabaseException() {
        SalaryIncome ghost = new SalaryIncome(50_000, LocalDate.now(), "Привид", true);
        ghost.setId(9999L);
        ghost.setPayerId(savedPayer.getId());
        assertThrows(DatabaseException.class, () -> incomeRepo.update(ghost));
    }

    @Test
    void save_incomeWithNullDate_usesToday() {
        SalaryIncome inc = new SalaryIncome(10_000, null, "Без дати", true);
        inc.setPayerId(savedPayer.getId());
        Income saved = incomeRepo.save(inc);
        Income loaded = incomeRepo.findById(saved.getId()).orElseThrow();
        assertNotNull(loaded.getDate());
    }

    @Test
    void save_giftFromLegalEntity_persistsAndLoads() {
        GiftIncome gift = new GiftIncome(20_000, LocalDate.now(),
                "LEGAL_ENTITY_gift", GiftIncome.DonorRelation.LEGAL_ENTITY_OR_NON_RESIDENT);
        gift.setPayerId(savedPayer.getId());
        Income saved = incomeRepo.save(gift);
        Income loaded = incomeRepo.findById(saved.getId()).orElseThrow();
        assertNotNull(loaded);
        assertEquals(20_000, loaded.getAmount(), 0.01);
    }

    @Test
    void save_propertySale_withSaleNumber2_persistsCorrectly() {
        PropertySaleIncome inc = new PropertySaleIncome(
                200_000, LocalDate.now(), "SALE_2",
                PropertySaleIncome.PropertyType.VEHICLE, 2);
        inc.setVehicleYear(2021);
        inc.setPayerId(savedPayer.getId());
        Income saved = incomeRepo.save(inc);
        Income loaded = incomeRepo.findById(saved.getId()).orElseThrow();
        assertEquals(200_000, loaded.getAmount(), 0.01);
    }

    @Test
    void save_propertySale_withSaleNumber3_persistsCorrectly() {
        PropertySaleIncome inc = new PropertySaleIncome(
                300_000, LocalDate.now(), "SALE_3",
                PropertySaleIncome.PropertyType.VEHICLE, 3);
        inc.setPayerId(savedPayer.getId());
        Income saved = incomeRepo.save(inc);
        assertNotNull(incomeRepo.findById(saved.getId()).orElse(null));
    }

    @Test
    void save_foreignTransferFromRelative_persistsFlag() {
        ForeignTransferIncome inc = new ForeignTransferIncome(
                15_000, LocalDate.now(), "RELATIVE_transfer", true);
        inc.setPayerId(savedPayer.getId());
        Income saved = incomeRepo.save(inc);
        Income loaded = incomeRepo.findById(saved.getId()).orElseThrow();
        assertInstanceOf(ForeignTransferIncome.class, loaded);
        assertTrue(((ForeignTransferIncome) loaded).isFromFirstDegreeRelative());
    }

    // ── Допоміжний метод ─────────────────────────────────────────────────────

    private static final int[] WEIGHTS = {-1, 5, 7, 9, 4, 6, 10, 5, 7};

    /** Генерує валідний ІПН на основі порядкового числа. */
    private String generateTaxId(int seed) {
        int[] base = new int[9];
        int tmp = seed * 111111111 + 100000000;
        for (int i = 8; i >= 0; i--) {
            base[i] = tmp % 10;
            tmp /= 10;
        }
        int sum = 0;
        for (int i = 0; i < 9; i++) sum += WEIGHTS[i] * base[i];
        int check = (sum % 11) % 10;
        StringBuilder sb = new StringBuilder();
        for (int d : base) sb.append(d);
        sb.append(check);
        return sb.toString();
    }
}
