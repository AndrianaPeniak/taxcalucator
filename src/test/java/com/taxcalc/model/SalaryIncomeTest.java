package com.taxcalc.model;

import com.taxcalc.exception.InvalidIncomeException;
import com.taxcalc.util.TaxConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SalaryIncomeTest {

    private TaxPayer normalPayer;
    private TaxPayer exemptPayer;
    private TaxPayer payerWithChildren;

    @BeforeEach
    void setUp() {
        normalPayer = new TaxPayer("Іван Петренко", "1234567899", 0, false, FopGroup.NONE);
        exemptPayer = new TaxPayer("Марія Захисна", "9876543215", 0, true,  FopGroup.NONE);
        payerWithChildren = new TaxPayer("Олена Коваль", "1111111118", 2, false, FopGroup.NONE);
    }

    @Test
    void calculateTax_normalPayer_appliesStandardRate() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "Зарплата", true);
        double tax = income.calculateTax(normalPayer);
        assertEquals(50_000 * TaxConstants.INCOME_TAX_RATE, tax, 0.01);
    }

    @Test
    void calculateTax_exemptPayer_returnsZero() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "Зарплата", true);
        assertEquals(0.0, income.calculateTax(exemptPayer), 0.01);
    }

    @Test
    void calculateTax_incomeBelowSocialBenefitLimit_appliesBenefit() {
        // Дохід нижче ліміту ПСП — застосовується пільга
        SalaryIncome income = new SalaryIncome(5_000, LocalDate.now(), "Зарплата", true);
        double expectedTaxable = Math.max(0, 5_000 - TaxConstants.SOCIAL_BENEFIT_BASE);
        double expected = expectedTaxable * TaxConstants.INCOME_TAX_RATE;
        assertEquals(expected, income.calculateTax(normalPayer), 0.01);
    }

    @Test
    void calculateTax_payerWith2Children_appliesEnhancedBenefit() {
        SalaryIncome income = new SalaryIncome(5_000, LocalDate.now(), "Зарплата", true);
        double benefit = TaxConstants.SOCIAL_BENEFIT_BASE * 1.5 * 2;
        double expectedTaxable = Math.max(0, 5_000 - benefit);
        double expected = expectedTaxable * TaxConstants.INCOME_TAX_RATE;
        assertEquals(expected, income.calculateTax(payerWithChildren), 0.01);
    }

    @Test
    void calculateMilitaryTax_normalPayer_appliesMilitaryRate() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "Зарплата", true);
        double expected = 50_000 * TaxConstants.MILITARY_TAX_RATE;
        assertEquals(expected, income.calculateMilitaryTax(normalPayer), 0.01);
    }

    @Test
    void calculateMilitaryTax_exemptPayer_returnsZero() {
        SalaryIncome income = new SalaryIncome(10_000, LocalDate.now(), "Зарплата", false);
        assertEquals(0.0, income.calculateMilitaryTax(exemptPayer), 0.01);
    }

    @Test
    void getIncomeTypeName_primaryEmployment_containsPrimary() {
        SalaryIncome income = new SalaryIncome(1_000, LocalDate.now(), "test", true);
        assertTrue(income.getIncomeTypeName().contains("основне"));
    }

    @Test
    void getIncomeTypeName_secondaryEmployment_containsSecondary() {
        SalaryIncome income = new SalaryIncome(1_000, LocalDate.now(), "test", false);
        assertTrue(income.getIncomeTypeName().contains("сумісництво"));
    }

    @Test
    void setAmount_negative_throwsException() {
        SalaryIncome income = new SalaryIncome();
        assertThrows(InvalidIncomeException.class, () -> income.setAmount(-1));
    }

    @Test
    void calculateTotalTax_isSum() {
        SalaryIncome income = new SalaryIncome(50_000, LocalDate.now(), "Зарплата", true);
        double expected = income.calculateTax(normalPayer) + income.calculateMilitaryTax(normalPayer);
        assertEquals(expected, income.calculateTotalTax(normalPayer), 0.01);
    }
}
