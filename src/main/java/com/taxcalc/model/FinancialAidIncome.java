package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;

import java.time.LocalDate;

/**
 * Матеріальна допомога (разова або нецільова).
 * <p>
 * Частина в межах ліміту (у 2024 р. — 3 470 грн = 2 × прожитковий мінімум)
 * звільняється від ПДФО (пп. 170.7.3 ПКУ).
 * Понад ліміт — 18 % ПДФО + 5 % ВЗ.
 */
public class FinancialAidIncome extends Income {

    public FinancialAidIncome() {}

    public FinancialAidIncome(double amount, LocalDate date, String description) {
        super(amount, date, description);
    }

    private double taxableAmount() {
        return Math.max(0, getAmount() - TaxConstants.FINANCIAL_AID_NON_TAXABLE_LIMIT);
    }

    @Override
    public double calculateTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        return taxableAmount() * TaxConstants.INCOME_TAX_RATE;
    }

    @Override
    public double calculateMilitaryTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        return taxableAmount() * TaxConstants.MILITARY_TAX_RATE;
    }

    @Override
    public String getIncomeTypeName() {
        return "Матеріальна допомога";
    }
}
