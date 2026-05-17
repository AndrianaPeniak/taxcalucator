package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;

import java.time.LocalDate;

/**
 * Дохід у вигляді заробітної плати з основного або додаткового місця роботи.
 * <p>
 * Ставка ПДФО — 18 %. Застосовується податкова соціальна пільга (ПСП),
 * якщо дохід не перевищує межу (2,5 × прожитковий мінімум станом на 1 січня
 * звітного року).
 * Військовий збір — 5 % (з 01.01.2025 підвищено з 1.5 % до 5 %).
 */
public class SalaryIncome extends Income {

    /** true — основне місце роботи; false — за сумісництвом. */
    private boolean primaryEmployment;

    public SalaryIncome() {}

    public SalaryIncome(double amount, LocalDate date, String description,
                        boolean primaryEmployment) {
        super(amount, date, description);
        this.primaryEmployment = primaryEmployment;
    }

    @Override
    public double calculateTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;

        double taxableAmount = getAmount();

        // Зменшення бази на ПСП (якщо дохід у межах ліміту)
        if (taxableAmount <= TaxConstants.SOCIAL_BENEFIT_INCOME_LIMIT) {
            double benefit = TaxConstants.SOCIAL_BENEFIT_BASE;
            // Підвищена ПСП на дітей (150 % базової за кожну дитину до 18 р.)
            if (payer.getChildrenCount() > 0) {
                benefit = TaxConstants.SOCIAL_BENEFIT_BASE * 1.5 * payer.getChildrenCount();
            }
            taxableAmount = Math.max(0, taxableAmount - benefit);
        }

        return taxableAmount * TaxConstants.INCOME_TAX_RATE;
    }

    @Override
    public double calculateMilitaryTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        return getAmount() * TaxConstants.MILITARY_TAX_RATE;
    }

    @Override
    public String getIncomeTypeName() {
        return primaryEmployment ? "Заробітна плата (основне місце роботи)"
                                 : "Заробітна плата (сумісництво)";
    }

    public boolean isPrimaryEmployment() { return primaryEmployment; }
    public void setPrimaryEmployment(boolean primaryEmployment) {
        this.primaryEmployment = primaryEmployment;
    }
}
