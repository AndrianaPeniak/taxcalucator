package com.taxcalc.exception;

/**
 * Виняток, що сигналізує про використання забороненого КВЕД
 * для спрощеної системи оподаткування.
 */
public class KvedNotAllowedException extends RuntimeException {

    private final String kvedCode;

    public KvedNotAllowedException(String kvedCode) {
        super("КВЕД " + kvedCode + " заборонений для спрощеної системи оподаткування (ст. 291.5 ПКУ).");
        this.kvedCode = kvedCode;
    }

    public String getKvedCode() {
        return kvedCode;
    }
}
