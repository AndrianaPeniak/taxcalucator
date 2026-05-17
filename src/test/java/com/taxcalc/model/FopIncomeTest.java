package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FopIncomeTest {

    private TaxPayer payerFop(FopGroup group) {
        return new TaxPayer("Підприємець", "1234567899", 0, false, group);
    }

    // ── Дозволені КВЕД ────────────────────────────────────────────────────────

    @Test
    void isKvedAllowed_itDevelopment_true() {
        FopIncome inc = new FopIncome(10_000, LocalDate.now(), "", "62.01");
        assertTrue(inc.isKvedAllowed());
    }

    @Test
    void isKvedAllowed_null_true() {
        FopIncome inc = new FopIncome(10_000, LocalDate.now(), "", null);
        assertTrue(inc.isKvedAllowed());
    }

    @Test
    void isKvedAllowed_blank_true() {
        FopIncome inc = new FopIncome(10_000, LocalDate.now(), "", "  ");
        assertTrue(inc.isKvedAllowed());
    }

    // ── Заборонені КВЕД ───────────────────────────────────────────────────────

    @Test
    void isKvedAllowed_financialActivity_false() {
        assertFalse(new FopIncome(1_000, LocalDate.now(), "", "64.19").isKvedAllowed());
        assertFalse(new FopIncome(1_000, LocalDate.now(), "", "65.11").isKvedAllowed());
        assertFalse(new FopIncome(1_000, LocalDate.now(), "", "66.12").isKvedAllowed());
    }

    @Test
    void isKvedAllowed_gambling_false() {
        assertFalse(new FopIncome(1_000, LocalDate.now(), "", "92.00").isKvedAllowed());
    }

    @Test
    void isKvedAllowed_mining_false() {
        assertFalse(new FopIncome(1_000, LocalDate.now(), "", "05.10").isKvedAllowed());
    }

    // ── Розрахунок ЄП ─────────────────────────────────────────────────────────

    @Test
    void calculateTax_group1_fixedRate() {
        FopIncome inc = new FopIncome(50_000, LocalDate.now(), "", "62.01");
        double tax = inc.calculateTax(payerFop(FopGroup.GROUP_1));
        assertEquals(TaxConstants.FOP_GROUP_1_MONTHLY_RATE, tax, 0.01);
    }

    @Test
    void calculateTax_group2_fixedRate() {
        FopIncome inc = new FopIncome(50_000, LocalDate.now(), "", "62.01");
        double tax = inc.calculateTax(payerFop(FopGroup.GROUP_2));
        assertEquals(TaxConstants.FOP_GROUP_2_MONTHLY_RATE, tax, 0.01);
    }

    @Test
    void calculateTax_group3_fivePercent() {
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "", "62.01");
        double tax = inc.calculateTax(payerFop(FopGroup.GROUP_3));
        assertEquals(100_000 * TaxConstants.FOP_GROUP_3_RATE, tax, 0.01);
    }

    @Test
    void calculateTax_none_eighteenPercent() {
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "", "62.01");
        double tax = inc.calculateTax(payerFop(FopGroup.NONE));
        assertEquals(100_000 * TaxConstants.INCOME_TAX_RATE, tax, 0.01);
    }

    @Test
    void calculateTax_forbiddenKved_alwaysEighteenPercent() {
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "", "64.19");
        // Незважаючи на групу — загальна ставка 18 %
        assertEquals(100_000 * TaxConstants.INCOME_TAX_RATE,
                inc.calculateTax(payerFop(FopGroup.GROUP_3)), 0.01);
    }

    @Test
    void calculateTax_exemptPayer_zero() {
        TaxPayer exempt = new TaxPayer("Пільговик", "3256789126", 0, true, FopGroup.GROUP_3);
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "", "62.01");
        assertEquals(0.0, inc.calculateTax(exempt), 0.01);
    }

    // ── Військовий збір ───────────────────────────────────────────────────────

    @Test
    void calculateMilitaryTax_group1_zero() {
        FopIncome inc = new FopIncome(50_000, LocalDate.now(), "", "62.01");
        assertEquals(0.0, inc.calculateMilitaryTax(payerFop(FopGroup.GROUP_1)), 0.01);
    }

    @Test
    void calculateMilitaryTax_group2_zero() {
        FopIncome inc = new FopIncome(50_000, LocalDate.now(), "", "62.01");
        assertEquals(0.0, inc.calculateMilitaryTax(payerFop(FopGroup.GROUP_2)), 0.01);
    }

    @Test
    void calculateMilitaryTax_group3_fivePercent() {
        FopIncome inc = new FopIncome(100_000, LocalDate.now(), "", "62.01");
        assertEquals(100_000 * TaxConstants.MILITARY_TAX_RATE,
                inc.calculateMilitaryTax(payerFop(FopGroup.GROUP_3)), 0.01);
    }

    @Test
    void getIncomeTypeName_containsKved() {
        FopIncome inc = new FopIncome(1_000, LocalDate.now(), "", "73.11");
        assertTrue(inc.getIncomeTypeName().contains("73.11"));
    }
}
