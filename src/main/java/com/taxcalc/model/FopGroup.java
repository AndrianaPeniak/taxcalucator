package com.taxcalc.model;

/**
 * Група платника єдиного податку (ФОП).
 * NONE означає, що особа не є ФОП і сплачує ПДФО за загальними правилами.
 */
public enum FopGroup {

    /** Не є підприємцем на спрощеній системі. */
    NONE("Загальна система / Не ФОП"),

    /** Перша група: готівковий виторг ≤ 167 МЗП, до 10 осіб. */
    GROUP_1("1-а група ФОП"),

    /** Друга група: виторг ≤ 834 МЗП, до 10 найманих. */
    GROUP_2("2-а група ФОП"),

    /** Третя група: виторг ≤ 1167 МЗП, ставка 5 % або 3 % (ПДВ). */
    GROUP_3("3-я група ФОП");

    private final String displayName;

    FopGroup(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
