package com.taxcalc.exception;

/**
 * Виняток, що виникає при введенні некоректних даних доходу
 * (від'ємна сума, відсутній тип і тд).
 */
public class InvalidIncomeException extends RuntimeException {

    public InvalidIncomeException(String message) {
        super(message);
    }

    public InvalidIncomeException(String message, Throwable cause) {
        super(message, cause);
    }
}
