package com.taxcalc.service;

import com.taxcalc.model.*;
import com.taxcalc.util.TaxConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaxCalculatorServiceTest {

    private TaxCalculatorService service;
    private TaxPayer payer;

    @BeforeEach
    void setUp() {
        service = new TaxCalculatorService();
        payer   = new TaxPayer("Тест", "1234567899", 0, false, FopGroup.NONE);
    }

    @Test
    void calculateTotalTaxes_emptyList_returnsEmpty() {
        List<TaxSummary> result = service.calculateTotalTaxes(payer, List.of());
        assertTrue(result.isEmpty());
    }

    @Test
    void calculateTotalTaxes_singleSalary_correctTotals() {
        SalaryIncome salary = new SalaryIncome(50_000, LocalDate.now(), "Зарплата", true);
        List<TaxSummary> summaries = service.calculateTotalTaxes(payer, List.of(salary));

        assertEquals(1, summaries.size());
        TaxSummary s = summaries.get(0);
        assertEquals(50_000 * TaxConstants.INCOME_TAX_RATE, s.getIncomeTax(), 0.01);
        assertEquals(50_000 * TaxConstants.MILITARY_TAX_RATE, s.getMilitaryTax(), 0.01);
    }

    @Test
    void calculateTotalTaxes_multiplIncomes_allCalculated() {
        List<Income> incomes = List.of(
                new SalaryIncome(30_000, LocalDate.now(), "ЗП", true),
                new RoyaltyIncome(10_000, LocalDate.now(), "Роялті"),
                new FinancialAidIncome(5_000, LocalDate.now(), "МД")
        );
        List<TaxSummary> summaries = service.calculateTotalTaxes(payer, incomes);
        assertEquals(3, summaries.size());
    }

    @Test
    void calculateTotalTaxes_exemptPayer_allTaxesZero() {
        TaxPayer exempt = new TaxPayer("Пільговик", "3256789126", 0, true, FopGroup.NONE);
        SalaryIncome salary = new SalaryIncome(100_000, LocalDate.now(), "ЗП", true);
        List<TaxSummary> summaries = service.calculateTotalTaxes(exempt, List.of(salary));

        assertEquals(0.0, summaries.get(0).getIncomeTax(), 0.01);
        assertEquals(0.0, summaries.get(0).getMilitaryTax(), 0.01);
    }

    @Test
    void sumIncomeTax_correctSum() {
        List<Income> incomes = List.of(
                new SalaryIncome(50_000, LocalDate.now(), "ЗП", true),
                new SalaryIncome(10_000, LocalDate.now(), "Сумісн.", false)
        );
        List<TaxSummary> summaries = service.calculateTotalTaxes(payer, incomes);
        double expected = (50_000 + 10_000) * TaxConstants.INCOME_TAX_RATE;
        assertEquals(expected, service.sumIncomeTax(summaries), 0.01);
    }

    @Test
    void sumMilitaryTax_correctSum() {
        List<Income> incomes = List.of(
                new SalaryIncome(50_000, LocalDate.now(), "ЗП", true)
        );
        List<TaxSummary> summaries = service.calculateTotalTaxes(payer, incomes);
        assertEquals(50_000 * TaxConstants.MILITARY_TAX_RATE, service.sumMilitaryTax(summaries), 0.01);
    }

    @Test
    void sumTotalTax_equalsIncomeAndMilitary() {
        List<Income> incomes = List.of(
                new SalaryIncome(60_000, LocalDate.now(), "ЗП", true)
        );
        List<TaxSummary> summaries = service.calculateTotalTaxes(payer, incomes);
        double expected = service.sumIncomeTax(summaries) + service.sumMilitaryTax(summaries);
        assertEquals(expected, service.sumTotalTax(summaries), 0.01);
    }

    @Test
    void applyChildBenefits_withChildren_reducesTax() {
        TaxPayer withKids = new TaxPayer("Батько", "1111111118", 2, false, FopGroup.NONE);
        double tax = 10_000.0;
        double reduced = service.applyChildBenefits(withKids, tax);
        assertTrue(reduced < tax);
        assertTrue(reduced >= 0);
    }

    @Test
    void applyChildBenefits_noChildren_unchanged() {
        double tax = 10_000.0;
        assertEquals(tax, service.applyChildBenefits(payer, tax), 0.01);
    }

    @Test
    void applyChildBenefits_neverNegative() {
        TaxPayer withKids = new TaxPayer("Батько", "1111111124", 10, false, FopGroup.NONE);
        double reduced = service.applyChildBenefits(withKids, 1.0);
        assertEquals(0.0, reduced, 0.01);
    }

    @Test
    void sumNetIncome_grossMinusTax() {
        SalaryIncome salary = new SalaryIncome(100_000, LocalDate.now(), "ЗП", true);
        List<Income> incomes = List.of(salary);
        List<TaxSummary> summaries = service.calculateTotalTaxes(payer, incomes);
        double net = service.sumNetIncome(payer, incomes, summaries);
        assertTrue(net < 100_000);
        assertTrue(net > 0);
    }
}
