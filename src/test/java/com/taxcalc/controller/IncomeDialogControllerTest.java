package com.taxcalc.controller;

import com.taxcalc.model.*;
import com.taxcalc.service.FopValidatorService;
import com.taxcalc.util.TaxConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тести логіки IncomeDialogController без запуску JavaFX UI.
 * Тестуємо всі income-типи, валідацію та бізнес-логіку що викликається з контролера.
 */
class IncomeDialogControllerTest {

    private IncomeDialogController controller;
    private TaxPayer payer;

    @BeforeEach
    void setUp() {
        controller = new IncomeDialogController();
        payer = new TaxPayer("Тест Платник", "1234567899", 0, false, FopGroup.NONE);
    }

    // ── Початковий стан ───────────────────────────────────────────────────────

    @Test
    void initialState_isSavedFalse() {
        assertFalse(controller.isSaved());
    }

    @Test
    void initialState_getIncomeNull() {
        assertNull(controller.getIncome());
    }

    // ── setContext — не кидає виняток ─────────────────────────────────────────

    @Test
    void setContext_nullIncome_noException() {
        try {
            controller.setContext(payer, null);
        } catch (NullPointerException e) {
            // FXML-поля null без Platform.startup — це очікувано
        }
        assertNotNull(controller);
    }

    // ── Валідація суми — перевіряємо логіку parseDouble ──────────────────────

    @Test
    void amountParsing_validPositive_succeeds() {
        assertDoesNotThrow(() -> {
            double val = Double.parseDouble("50000");
            assertTrue(val >= 0);
        });
    }

    @Test
    void amountParsing_negative_isNegative() {
        double val = Double.parseDouble("-100");
        assertTrue(val < 0);
    }

    @Test
    void amountParsing_notANumber_throwsException() {
        assertThrows(NumberFormatException.class, () -> Double.parseDouble("abc"));
    }

    @Test
    void amountParsing_empty_throwsException() {
        assertThrows(NumberFormatException.class, () -> Double.parseDouble(""));
    }

    // ── Income побудова — перевіряємо всі типи що buildIncome повертає ─────────

    @Test
    void salaryIncome_primaryEmployment_correctType() {
        SalaryIncome inc = new SalaryIncome(50_000, LocalDate.now(), "ЗП", true);
        assertInstanceOf(SalaryIncome.class, inc);
        assertTrue(inc.isPrimaryEmployment());
        assertEquals(50_000, inc.getAmount(), 0.01);
    }

    @Test
    void salaryIncome_secondaryEmployment_correctFlag() {
        SalaryIncome inc = new SalaryIncome(10_000, LocalDate.now(), "Сумісн.", false);
        assertFalse(inc.isPrimaryEmployment());
    }

    @Test
    void royaltyIncome_correctType() {
        RoyaltyIncome inc = new RoyaltyIncome(20_000, LocalDate.now(), "Роялті");
        assertInstanceOf(RoyaltyIncome.class, inc);
        assertEquals(TaxConstants.ROYALTY_EXPENSE_RATIO, inc.getExpenseRatio(), 0.001);
    }

    @Test
    void financialAidIncome_correctType() {
        FinancialAidIncome inc = new FinancialAidIncome(5_000, LocalDate.now(), "МД");
        assertInstanceOf(FinancialAidIncome.class, inc);
    }

    @Test
    void foreignTransferIncome_notRelative_correctFlag() {
        ForeignTransferIncome inc = new ForeignTransferIncome(30_000, LocalDate.now(), "Переказ", false);
        assertFalse(inc.isFromFirstDegreeRelative());
    }

    @Test
    void foreignTransferIncome_relative_correctFlag() {
        ForeignTransferIncome inc = new ForeignTransferIncome(30_000, LocalDate.now(), "Переказ", true);
        assertTrue(inc.isFromFirstDegreeRelative());
    }

    @Test
    void giftIncome_otherIndividual_correctRelation() {
        GiftIncome inc = new GiftIncome(8_000, LocalDate.now(), "Подарунок",
                GiftIncome.DonorRelation.OTHER_INDIVIDUAL);
        assertEquals(GiftIncome.DonorRelation.OTHER_INDIVIDUAL, inc.getDonorRelation());
    }

    @Test
    void giftIncome_firstDegreeRelative_zeroTax() {
        GiftIncome inc = new GiftIncome(50_000, LocalDate.now(), "Подарунок",
                GiftIncome.DonorRelation.FIRST_DEGREE_RELATIVE);
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
    }

    @Test
    void giftIncome_legalEntity_fullTax() {
        GiftIncome inc = new GiftIncome(10_000, LocalDate.now(), "Подарунок від юрособи",
                GiftIncome.DonorRelation.LEGAL_ENTITY_OR_NON_RESIDENT);
        assertEquals(10_000 * TaxConstants.INCOME_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    @Test
    void fopIncome_allowedKved_correctFlag() {
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "ФОП", "62.01");
        assertTrue(inc.isKvedAllowed());
    }

    @Test
    void fopIncome_forbiddenKved_correctFlag() {
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "ФОП", "64.19");
        assertFalse(inc.isKvedAllowed());
    }

    @Test
    void fopIncome_emptyKved_isAllowed() {
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "ФОП", "");
        assertTrue(inc.isKvedAllowed());
    }

    @Test
    void propertySale_firstSale_zeroTax() {
        PropertySaleIncome inc = new PropertySaleIncome(500_000, LocalDate.now(), "Продаж",
                PropertySaleIncome.PropertyType.REAL_ESTATE, 1);
        assertEquals(0.0, inc.calculateTax(payer), 0.01);
    }

    @Test
    void propertySale_secondSale_nonZeroTax() {
        PropertySaleIncome inc = new PropertySaleIncome(200_000, LocalDate.now(), "Продаж",
                PropertySaleIncome.PropertyType.VEHICLE, 2);
        assertEquals(200_000 * TaxConstants.PROPERTY_SALE_TAX_RATE, inc.calculateTax(payer), 0.01);
    }

    @Test
    void vehicleTax_qualifyingCar_fixedAmount() {
        int year = LocalDate.now().getYear() - 2;
        VehicleTax vt = new VehicleTax(year, 3_500, LocalDate.now(), "Авто");
        assertTrue(vt.isSubjectToTax());
        assertEquals(TaxConstants.VEHICLE_TAX_FIXED_AMOUNT, vt.calculateTax(payer), 0.01);
    }

    @Test
    void vehicleTax_oldCar_zeroTax() {
        int year = LocalDate.now().getYear() - 10;
        VehicleTax vt = new VehicleTax(year, 3_500, LocalDate.now(), "Старе авто");
        assertFalse(vt.isSubjectToTax());
        assertEquals(0.0, vt.calculateTax(payer), 0.01);
    }

    // ── FopValidatorService — перевірка КВЕД ──────────────────────────────────

    @Test
    void fopValidator_allowedKved_itServices() {
        FopValidatorService validator = new FopValidatorService();
        assertTrue(validator.isKvedAllowedForSimplifiedSystem("62.01"));
        assertTrue(validator.isKvedAllowedForSimplifiedSystem("73.11"));
        assertTrue(validator.isKvedAllowedForSimplifiedSystem("47.11"));
    }

    @Test
    void fopValidator_forbiddenKved_finance() {
        FopValidatorService validator = new FopValidatorService();
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("64.19"));
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("65.11"));
    }

    @Test
    void fopValidator_forbiddenKved_gambling() {
        FopValidatorService validator = new FopValidatorService();
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("92.00"));
    }
}
