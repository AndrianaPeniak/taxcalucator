package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Покриває геттери, сеттери та гілки, які не охоплені спеціалізованими тестами.
 */
class ModelCoverageTest {

    private static final LocalDate NOW = LocalDate.now();
    private static final TaxPayer PAYER =
            new TaxPayer("Тест", "1234567899", 0, false, FopGroup.NONE);

    // ── TaxSummary ────────────────────────────────────────────────────────────

    @Test
    void taxSummary_getters_returnCorrectValues() {
        SalaryIncome income = new SalaryIncome(50_000, NOW, "ЗП", true);
        TaxSummary s = new TaxSummary(income, 9_000, 2_500);
        assertEquals(income,   s.getIncome());
        assertEquals(9_000,    s.getIncomeTax(),   0.01);
        assertEquals(2_500,    s.getMilitaryTax(), 0.01);
        assertEquals(11_500,   s.getTotalTax(),    0.01);
        assertEquals(50_000,   s.getIncomeAmount(), 0.01);
        assertNotNull(s.getIncomeTypeName());
        assertNotNull(s.toString());
    }

    // ── Income base class ─────────────────────────────────────────────────────

    @Test
    void income_settersAndGetters_work() {
        SalaryIncome inc = new SalaryIncome();
        inc.setId(42L);
        inc.setPayerId(7L);
        inc.setAmount(100_000);
        inc.setDate(NOW);
        inc.setDescription("Тест опис");

        assertEquals(42L,        inc.getId());
        assertEquals(7L,         inc.getPayerId());
        assertEquals(100_000,    inc.getAmount(), 0.01);
        assertEquals(NOW,        inc.getDate());
        assertEquals("Тест опис", inc.getDescription());
        assertNotNull(inc.toString());
    }

    @Test
    void income_setDate_null_usesToday() {
        SalaryIncome inc = new SalaryIncome(1_000, NOW, "desc", true);
        inc.setDate(null);
        assertNotNull(inc.getDate());
    }

    @Test
    void income_equals_sameId_equal() {
        SalaryIncome a = new SalaryIncome(1_000, NOW, "a", true);
        SalaryIncome b = new SalaryIncome(2_000, NOW, "b", false);
        a.setId(1L);
        b.setId(1L);
        assertEquals(a, b);
    }

    @Test
    void income_equals_zeroId_notEqual() {
        SalaryIncome a = new SalaryIncome(1_000, NOW, "a", true);
        SalaryIncome b = new SalaryIncome(1_000, NOW, "a", true);
        // id=0 — обидва нові, не рівні
        assertNotEquals(a, b);
    }

    @Test
    void income_equals_null_notEqual() {
        SalaryIncome a = new SalaryIncome(1_000, NOW, "a", true);
        a.setId(1L);
        assertNotEquals(null, a);
    }

    @Test
    void income_hashCode_sameId_sameHash() {
        SalaryIncome a = new SalaryIncome(1_000, NOW, "a", true);
        SalaryIncome b = new SalaryIncome(2_000, NOW, "b", false);
        a.setId(5L);
        b.setId(5L);
        assertEquals(a.hashCode(), b.hashCode());
    }

    // ── PropertySaleIncome ────────────────────────────────────────────────────

    @Test
    void propertySaleIncome_settersGetters_work() {
        PropertySaleIncome inc = new PropertySaleIncome();
        inc.setPropertyType(PropertySaleIncome.PropertyType.VEHICLE);
        inc.setSaleNumberThisYear(2);
        inc.setVehicleYear(2020);
        inc.setAmount(200_000);

        assertEquals(PropertySaleIncome.PropertyType.VEHICLE, inc.getPropertyType());
        assertEquals(2,     inc.getSaleNumberThisYear());
        assertEquals(2020,  inc.getVehicleYear());
    }

    @Test
    void propertySaleIncome_otherType_eighteenPercent() {
        PropertySaleIncome inc = new PropertySaleIncome(100_000, NOW, "Інше",
                PropertySaleIncome.PropertyType.OTHER, 1);
        assertEquals(100_000 * TaxConstants.INCOME_TAX_RATE,
                inc.calculateTax(PAYER), 0.01);
    }

    @Test
    void propertySaleIncome_militaryTax_zeroWhenFirstSale() {
        PropertySaleIncome inc = new PropertySaleIncome(500_000, NOW, "Перший продаж",
                PropertySaleIncome.PropertyType.REAL_ESTATE, 1);
        assertEquals(0.0, inc.calculateMilitaryTax(PAYER), 0.01);
    }

    @Test
    void propertySaleIncome_militaryTax_nonZeroOnSecondSale() {
        PropertySaleIncome inc = new PropertySaleIncome(200_000, NOW, "Другий продаж",
                PropertySaleIncome.PropertyType.VEHICLE, 2);
        assertEquals(200_000 * TaxConstants.MILITARY_TAX_RATE,
                inc.calculateMilitaryTax(PAYER), 0.01);
    }

    @Test
    void propertySaleIncome_getIncomeTypeName_containsInfo() {
        PropertySaleIncome inc = new PropertySaleIncome(100_000, NOW, "desc",
                PropertySaleIncome.PropertyType.REAL_ESTATE, 1);
        String name = inc.getIncomeTypeName();
        assertTrue(name.contains("нерухомість"));
        assertTrue(name.contains("1"));
    }

    // ── VehicleTax ────────────────────────────────────────────────────────────

    @Test
    void vehicleTax_settersGetters_work() {
        VehicleTax vt = new VehicleTax();
        vt.setVehicleYear(2022);
        vt.setEngineVolume(4_000);
        assertEquals(2022,  vt.getVehicleYear());
        assertEquals(4_000, vt.getEngineVolume());
    }

    @Test
    void vehicleTax_newCar_isSubjectToTax() {
        int year = LocalDate.now().getYear() - 2;
        VehicleTax vt = new VehicleTax(year, 3_500, NOW, "Авто");
        assertTrue(vt.isSubjectToTax());
    }

    @Test
    void vehicleTax_exemptPayer_zeroTax() {
        TaxPayer exempt = new TaxPayer("П", "3256789126", 0, true, FopGroup.NONE);
        int year = LocalDate.now().getYear() - 2;
        VehicleTax vt = new VehicleTax(year, 4_000, NOW, "Авто");
        assertEquals(0.0, vt.calculateTax(exempt), 0.01);
    }

    // ── GiftIncome ────────────────────────────────────────────────────────────

    @Test
    void giftIncome_settersGetters_work() {
        GiftIncome inc = new GiftIncome();
        inc.setDonorRelation(GiftIncome.DonorRelation.FIRST_DEGREE_RELATIVE);
        assertEquals(GiftIncome.DonorRelation.FIRST_DEGREE_RELATIVE, inc.getDonorRelation());
    }

    @Test
    void giftIncome_belowLimit_otherIndividual_zeroTax() {
        GiftIncome inc = new GiftIncome(500, NOW, "Подарунок",
                GiftIncome.DonorRelation.OTHER_INDIVIDUAL);
        // Сума менша за ліміт — нуль
        assertEquals(0.0, inc.calculateTax(PAYER), 0.01);
    }

    @Test
    void giftIncome_exemptPayer_zeroMilitaryTax() {
        TaxPayer exempt = new TaxPayer("П", "3256789126", 0, true, FopGroup.NONE);
        GiftIncome inc = new GiftIncome(10_000, NOW, "Подарунок",
                GiftIncome.DonorRelation.OTHER_INDIVIDUAL);
        assertEquals(0.0, inc.calculateMilitaryTax(exempt), 0.01);
    }

    // ── ForeignTransferIncome ─────────────────────────────────────────────────

    @Test
    void foreignTransfer_setterGetter_work() {
        ForeignTransferIncome inc = new ForeignTransferIncome();
        inc.setFromFirstDegreeRelative(true);
        assertTrue(inc.isFromFirstDegreeRelative());
        assertTrue(inc.getIncomeTypeName().contains("родича"));
    }

    @Test
    void foreignTransfer_notRelative_incomeTypeName() {
        ForeignTransferIncome inc = new ForeignTransferIncome(1_000, NOW, "desc", false);
        assertFalse(inc.getIncomeTypeName().contains("родича"));
    }

    // ── FinancialAidIncome ────────────────────────────────────────────────────

    @Test
    void financialAid_defaultConstructor_works() {
        FinancialAidIncome inc = new FinancialAidIncome();
        inc.setAmount(1_000);
        assertEquals(1_000, inc.getAmount(), 0.01);
        assertNotNull(inc.getIncomeTypeName());
    }

    // ── RoyaltyIncome ─────────────────────────────────────────────────────────

    @Test
    void royaltyIncome_setterGetter_work() {
        RoyaltyIncome inc = new RoyaltyIncome(10_000, NOW, "desc");
        inc.setExpenseRatio(0.30);
        assertEquals(0.30, inc.getExpenseRatio(), 0.001);
    }

    @Test
    void royaltyIncome_defaultConstructor_works() {
        RoyaltyIncome inc = new RoyaltyIncome();
        assertEquals(TaxConstants.ROYALTY_EXPENSE_RATIO, inc.getExpenseRatio(), 0.001);
    }

    // ── SalaryIncome ──────────────────────────────────────────────────────────

    @Test
    void salaryIncome_defaultConstructor_works() {
        SalaryIncome inc = new SalaryIncome();
        inc.setPrimaryEmployment(false);
        assertFalse(inc.isPrimaryEmployment());
    }

    // ── FopIncome ─────────────────────────────────────────────────────────────

    @Test
    void fopIncome_defaultConstructor_works() {
        FopIncome inc = new FopIncome();
        inc.setKvedCode("62.01");
        assertEquals("62.01", inc.getKvedCode());
    }

    // ── TaxPayer ──────────────────────────────────────────────────────────────

    @Test
    void taxPayer_setTaxId_works() {
        TaxPayer p = new TaxPayer();
        p.setTaxId("1234567899");
        assertEquals("1234567899", p.getTaxId());
    }

    @Test
    void taxPayer_equals_differentObject_notEqual() {
        TaxPayer p = new TaxPayer("А", "1234567899", 0, false, FopGroup.NONE);
        assertNotEquals(p, "рядок");
    }

    @Test
    void taxPayer_equals_self_equal() {
        TaxPayer p = new TaxPayer("А", "1234567899", 0, false, FopGroup.NONE);
        assertEquals(p, p);
    }

    // ── FopGroup ──────────────────────────────────────────────────────────────

    @Test
    void fopGroup_allValues_haveDisplayName() {
        for (FopGroup g : FopGroup.values()) {
            assertNotNull(g.getDisplayName());
            assertNotNull(g.toString());
            assertFalse(g.getDisplayName().isBlank());
        }
    }
}
