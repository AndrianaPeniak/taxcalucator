package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;

import java.time.LocalDate;

/**
 * Авторська винагорода (роялті).
 * <p>
 * Оподатковується ПДФО за ставкою 18 % та ВЗ 5 %.
 * Витрати у розмірі 40 % від доходу можна врахувати як документально
 * підтверджені витрати (ст. 170.3 ПКУ). У спрощеній моделі витрати
 * враховуються автоматично.
 */
public class RoyaltyIncome extends Income {

    /**
     * Коефіцієнт документально підтверджених витрат (0.4 = 40 %).
     * За потреби може бути змінений.
     */
    private double expenseRatio;

    public RoyaltyIncome() {
        this.expenseRatio = TaxConstants.ROYALTY_EXPENSE_RATIO;
    }

    public RoyaltyIncome(double amount, LocalDate date, String description) {
        super(amount, date, description);
        this.expenseRatio = TaxConstants.ROYALTY_EXPENSE_RATIO;
    }

    public RoyaltyIncome(double amount, LocalDate date, String description, double expenseRatio) {
        super(amount, date, description);
        if (expenseRatio < 0 || expenseRatio > 1) {
            throw new IllegalArgumentException("Коефіцієнт витрат має бути від 0 до 1");
        }
        this.expenseRatio = expenseRatio;
    }

    /** Оподатковувана база з урахуванням витрат. */
    private double taxableAmount() {
        return getAmount() * (1 - expenseRatio);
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
        return "Авторська винагорода (роялті)";
    }

    public double getExpenseRatio() { return expenseRatio; }
    public void setExpenseRatio(double expenseRatio) { this.expenseRatio = expenseRatio; }
}
