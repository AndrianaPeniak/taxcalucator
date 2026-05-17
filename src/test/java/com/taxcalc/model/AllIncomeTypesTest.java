package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тести для всіх підкласів Income, крім SalaryIncome (окремий файл).
 */
class AllIncomeTypesTest {

    private TaxPayer payer;
    private TaxPayer exemptPayer;

    @BeforeEach
    void setUp() {
        payer       = new TaxPayer("Тестовий Платник", "1234567899", 0, false, FopGroup.NONE);
        exemptPayer = new TaxPayer("Пільговик", "3256789126", 0, true, FopGroup.NONE);
    }

    // ── RoyaltyIncome ────────────────────────────────────────────────────────

    @Test
    void royalty_taxReducedByExpenseRatio() {
        RoyaltyIncome inc = new RoyaltyIncome(10_000, LocalDate.now(), "Роялті");
        double taxable = 10_000 * (1 - TaxConstants.ROYALTY_EXPENSE_RATIO);
        assertEquals(taxable * TaxConstants.INCOME_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    @Test
    void royalty_militaryTaxOnReducedBase() {
        RoyaltyIncome inc = new RoyaltyIncome(10_000, LocalDate.now(), "Роялті");
        double taxable = 10_000 * (1 - TaxConstants.ROYALTY_EXPENSE_RATIO);
        assertEquals(taxable * TaxConstants.MILITARY_TAX_RATE, inc.calculateMilitaryTax(payer), 0.01);
    }

    @Test
    void royalty_customExpenseRatio_appliedCorrectly() {
        RoyaltyIncome inc = new RoyaltyIncome(10_000, LocalDate.now(), "Роялті", 0.20);
        double taxable = 10_000 * 0.80;
        assertEquals(taxable * TaxConstants.INCOME_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    @Test
    void royalty_invalidExpenseRatio_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> new RoyaltyIncome(1_000, LocalDate.now(), "test", 1.5));
    }

    // ── PropertySaleIncome ────────────────────────────────────────────────────

    @Test
    void propertySale_firstRealEstate_zeroTax() {
        PropertySaleIncome inc = new PropertySaleIncome(500_000, LocalDate.now(), "Продаж",
                PropertySaleIncome.PropertyType.REAL_ESTATE, 1);
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
        assertEquals(0.0, inc.calculateMilitaryTax(payer), 0.01);
    }

    @Test
    void propertySale_secondRealEstate_fivePercent() {
        PropertySaleIncome inc = new PropertySaleIncome(500_000, LocalDate.now(), "Продаж",
                PropertySaleIncome.PropertyType.REAL_ESTATE, 2);
        assertEquals(500_000 * TaxConstants.PROPERTY_SALE_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    @Test
    void propertySale_firstVehicle_zeroTax() {
        PropertySaleIncome inc = new PropertySaleIncome(200_000, LocalDate.now(), "Авто",
                PropertySaleIncome.PropertyType.VEHICLE, 1);
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
    }

    @Test
    void propertySale_secondVehicle_fivePercent() {
        PropertySaleIncome inc = new PropertySaleIncome(200_000, LocalDate.now(), "Авто",
                PropertySaleIncome.PropertyType.VEHICLE, 2);
        assertEquals(200_000 * TaxConstants.PROPERTY_SALE_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    @Test
    void propertySale_thirdVehicle_eighteenPercent() {
        PropertySaleIncome inc = new PropertySaleIncome(200_000, LocalDate.now(), "Авто",
                PropertySaleIncome.PropertyType.VEHICLE, 3);
        assertEquals(200_000 * TaxConstants.INCOME_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    // ── GiftIncome ────────────────────────────────────────────────────────────

    @Test
    void gift_fromFirstDegreeRelative_zeroTax() {
        GiftIncome inc = new GiftIncome(50_000, LocalDate.now(), "Подарунок",
                GiftIncome.DonorRelation.FIRST_DEGREE_RELATIVE);
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
        assertEquals(0.0, inc.calculateMilitaryTax(payer), 0.01);
    }

    @Test
    void gift_fromOtherIndividual_taxOnExcessOverLimit() {
        GiftIncome inc = new GiftIncome(10_000, LocalDate.now(), "Подарунок",
                GiftIncome.DonorRelation.OTHER_INDIVIDUAL);
        double taxable = Math.max(0, 10_000 - TaxConstants.GIFT_NON_TAXABLE_LIMIT);
        assertEquals(taxable * TaxConstants.GIFT_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    @Test
    void gift_fromLegalEntity_fullEighteenPercent() {
        GiftIncome inc = new GiftIncome(10_000, LocalDate.now(), "Подарунок від юрособи",
                GiftIncome.DonorRelation.LEGAL_ENTITY_OR_NON_RESIDENT);
        assertEquals(10_000 * TaxConstants.INCOME_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    // ── ForeignTransferIncome ─────────────────────────────────────────────────

    @Test
    void foreignTransfer_fromRelative_zeroTax() {
        ForeignTransferIncome inc = new ForeignTransferIncome(20_000, LocalDate.now(), "Переказ", true);
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
    }

    @Test
    void foreignTransfer_fromStranger_eighteenPercent() {
        ForeignTransferIncome inc = new ForeignTransferIncome(20_000, LocalDate.now(), "Переказ", false);
        assertEquals(20_000 * TaxConstants.INCOME_TAX_RATE, inc.calculateTax(payer), 0.01);
        assertEquals(20_000 * TaxConstants.MILITARY_TAX_RATE, inc.calculateMilitaryTax(payer), 0.01);
    }

    // ── FinancialAidIncome ────────────────────────────────────────────────────

    @Test
    void financialAid_belowLimit_zeroTax() {
        FinancialAidIncome inc = new FinancialAidIncome(
                TaxConstants.FINANCIAL_AID_NON_TAXABLE_LIMIT - 1, LocalDate.now(), "МД");
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
    }

    @Test
    void financialAid_aboveLimit_taxOnExcess() {
        double amount = TaxConstants.FINANCIAL_AID_NON_TAXABLE_LIMIT + 5_000;
        FinancialAidIncome inc = new FinancialAidIncome(amount, LocalDate.now(), "МД");
        assertEquals(5_000 * TaxConstants.INCOME_TAX_RATE, inc.calculateTax(payer), 0.01);
        assertEquals(5_000 * TaxConstants.MILITARY_TAX_RATE, inc.calculateMilitaryTax(payer), 0.01);
    }

    // ── VehicleTax ────────────────────────────────────────────────────────────

    @Test
    void vehicleTax_qualifyingCar_fixedAmount() {
        int year = LocalDate.now().getYear() - 3;
        VehicleTax vt = new VehicleTax(year, 3_500, LocalDate.now(), "Авто");
        assertTrue(vt.isSubjectToTax());
        assertEquals(TaxConstants.VEHICLE_TAX_FIXED_AMOUNT, vt.calculateTax(payer), 0.01);
    }

    @Test
    void vehicleTax_oldCar_notSubject() {
        int year = LocalDate.now().getYear() - 10;
        VehicleTax vt = new VehicleTax(year, 3_500, LocalDate.now(), "Старе авто");
        assertFalse(vt.isSubjectToTax());
        assertEquals(0.0, vt.calculateTax(payer), 0.01);
    }

    @Test
    void vehicleTax_smallEngine_notSubject() {
        int year = LocalDate.now().getYear() - 2;
        VehicleTax vt = new VehicleTax(year, 1_500, LocalDate.now(), "Мале авто");
        assertFalse(vt.isSubjectToTax());
    }

    @Test
    void vehicleTax_militaryTaxAlwaysZero() {
        int year = LocalDate.now().getYear() - 2;
        VehicleTax vt = new VehicleTax(year, 4_000, LocalDate.now(), "Авто");
        assertEquals(0.0, vt.calculateMilitaryTax(payer), 0.01);
    }

    @Test
    void anyIncome_exemptPayer_zeroTax() {
        RoyaltyIncome inc = new RoyaltyIncome(100_000, LocalDate.now(), "Роялті");
        assertEquals(0.0, inc.calculateTax(exemptPayer), 0.01);
        assertEquals(0.0, inc.calculateMilitaryTax(exemptPayer), 0.01);
    }
}
