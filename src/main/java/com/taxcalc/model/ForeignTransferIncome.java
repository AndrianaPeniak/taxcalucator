package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;

import java.time.LocalDate;

/**
 * Дохід у вигляді грошового переказу з-за кордону.
 * <p>
 * За загальним правилом оподатковується як інший дохід:
 * 18 % ПДФО + 5 % ВЗ.
 * Якщо переказ надійшов від члена сім'ї 1-го ступеня споріднення —
 * звільняється від оподаткування (п. 165.1.14 ПКУ).
 */
public class ForeignTransferIncome extends Income {

    /** Переказ від члена сім'ї 1-го ступеня → 0 % (п. 165.1.14 ПКУ). */
    private boolean fromFirstDegreeRelative;

    public ForeignTransferIncome() {}

    public ForeignTransferIncome(double amount, LocalDate date, String description,
                                 boolean fromFirstDegreeRelative) {
        super(amount, date, description);
        this.fromFirstDegreeRelative = fromFirstDegreeRelative;
    }

    @Override
    public double calculateTax(TaxPayer payer) {
        if (payer.isExempt() || fromFirstDegreeRelative) return 0.0;
        return getAmount() * TaxConstants.INCOME_TAX_RATE;
    }

    @Override
    public double calculateMilitaryTax(TaxPayer payer) {
        if (payer.isExempt() || fromFirstDegreeRelative) return 0.0;
        return getAmount() * TaxConstants.MILITARY_TAX_RATE;
    }

    @Override
    public String getIncomeTypeName() {
        return fromFirstDegreeRelative
                ? "Переказ з-за кордону (від родича 1-го ступеня)"
                : "Переказ з-за кордону";
    }

    public boolean isFromFirstDegreeRelative() { return fromFirstDegreeRelative; }
    public void setFromFirstDegreeRelative(boolean fromFirstDegreeRelative) {
        this.fromFirstDegreeRelative = fromFirstDegreeRelative;
    }
}
