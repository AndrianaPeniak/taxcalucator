package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;

import java.time.LocalDate;
import java.util.Set;

/**
 * Дохід фізичної особи-підприємця (ФОП) на спрощеній системі оподаткування.
 * <p>
 * Ставки єдиного податку (ЄП):
 *   1 група: фіксована щомісячна ставка
 *   2 група: фіксована щомісячна ставка
 *   3 група: 5 % від виторгу (без ПДВ)
 * ВЗ для ФОП 3 групи — 5 %; 1-2 групи — не сплачують ВЗ з підприємницького доходу.
 * <p>
 * Перелік заборонених КВЕД-префіксів зберігається у статичному полі,
 * щоб уникнути циклічної залежності model→service.
 * Повна валідація КВЕД — у {@code FopValidatorService}.
 */
public class FopIncome extends Income {

    /**
     * Заборонені КВЕД-префікси для спрощеної системи (ст. 291.5 ПКУ).
     * Повний перелік знаходиться у {@code FopValidatorService}.
     */
    private static final Set<String> FORBIDDEN_PREFIXES = Set.of(
            "64", "65", "66", "05", "06", "07", "08", "09",
            "11", "12", "19", "92", "53", "69"
    );

    /** Код виду економічної діяльності (КВЕД). */
    private String kvedCode;

    public FopIncome() {}

    public FopIncome(double amount, LocalDate date, String description, String kvedCode) {
        super(amount, date, description);
        this.kvedCode = kvedCode;
    }

    @Override
    public double calculateTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        if (!isKvedAllowed()) {
            return getAmount() * TaxConstants.INCOME_TAX_RATE;
        }
        return switch (payer.getFopGroup()) {
            case GROUP_1 -> TaxConstants.FOP_GROUP_1_MONTHLY_RATE;
            case GROUP_2 -> TaxConstants.FOP_GROUP_2_MONTHLY_RATE;
            case GROUP_3 -> getAmount() * TaxConstants.FOP_GROUP_3_RATE;
            case NONE    -> getAmount() * TaxConstants.INCOME_TAX_RATE;
        };
    }

    @Override
    public double calculateMilitaryTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        return switch (payer.getFopGroup()) {
            case GROUP_1, GROUP_2 -> 0.0;
            case GROUP_3, NONE    -> getAmount() * TaxConstants.MILITARY_TAX_RATE;
        };
    }

    @Override
    public String getIncomeTypeName() {
        return "Дохід ФОП (КВЕД: " + kvedCode + ")";
    }

    /**
     * Перевіряє заборону КВЕД за префіксом без звернення до сервісного шару.
     */
    public boolean isKvedAllowed() {
        if (kvedCode == null || kvedCode.isBlank()) return true;
        String normalized = kvedCode.trim();
        for (String forbidden : FORBIDDEN_PREFIXES) {
            if (normalized.startsWith(forbidden)) return false;
        }
        return true;
    }

    public String getKvedCode() { return kvedCode; }
    public void setKvedCode(String kvedCode) { this.kvedCode = kvedCode; }
}
