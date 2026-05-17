package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;

import java.time.LocalDate;

/**
 * Дохід у вигляді подарунка (грошові кошти або майно).
 * <p>
 * Ставки (ст. 174 ПКУ):
 *   — Члени сім'ї 1-го ступеня споріднення → 0 %
 *   — Інші фізичні особи → 5 % ПДФО + 5 % ВЗ
 *   — Від юридичних осіб / нерезидентів → 18 % ПДФО + 5 % ВЗ
 * Неоподатковуваний ліміт для грошових подарунків від фізосіб —
 * 25 % від однієї мінімальної заробітної плати на місяць.
 */
public class GiftIncome extends Income {

    public enum DonorRelation {
        FIRST_DEGREE_RELATIVE,   // батьки, діти, подружжя
        OTHER_INDIVIDUAL,        // інша фізична особа
        LEGAL_ENTITY_OR_NON_RESIDENT
    }

    private DonorRelation donorRelation;

    public GiftIncome() {}

    public GiftIncome(double amount, LocalDate date, String description,
                      DonorRelation donorRelation) {
        super(amount, date, description);
        this.donorRelation = donorRelation;
    }

    @Override
    public double calculateTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        return switch (donorRelation) {
            case FIRST_DEGREE_RELATIVE -> 0.0;
            case OTHER_INDIVIDUAL -> {
                double taxable = Math.max(0, getAmount() - TaxConstants.GIFT_NON_TAXABLE_LIMIT);
                yield taxable * TaxConstants.GIFT_TAX_RATE;
            }
            case LEGAL_ENTITY_OR_NON_RESIDENT -> getAmount() * TaxConstants.INCOME_TAX_RATE;
        };
    }

    @Override
    public double calculateMilitaryTax(TaxPayer payer) {
        if (payer.isExempt() || donorRelation == DonorRelation.FIRST_DEGREE_RELATIVE) return 0.0;
        double taxable = donorRelation == DonorRelation.OTHER_INDIVIDUAL
                ? Math.max(0, getAmount() - TaxConstants.GIFT_NON_TAXABLE_LIMIT)
                : getAmount();
        return taxable * TaxConstants.MILITARY_TAX_RATE;
    }

    @Override
    public String getIncomeTypeName() {
        return "Подарунок (" + donorRelation.name() + ")";
    }

    public DonorRelation getDonorRelation() { return donorRelation; }
    public void setDonorRelation(DonorRelation donorRelation) { this.donorRelation = donorRelation; }
}
