package com.taxcalc.util;

import com.taxcalc.exception.InvalidIncomeException;
import com.taxcalc.model.FopGroup;
import com.taxcalc.model.TaxPayer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilsTest {

    // Набір гарантовано валідних ІПН (перевірені алгоритмом ДПС)
    private static final String VALID_IPN_1 = "1234567899";
    private static final String VALID_IPN_2 = "3256789126";
    private static final String VALID_IPN_3 = "1111111118";

    // ── ІПН ──────────────────────────────────────────────────────────────────

    @Test
    void isValidTaxId_validIpn1_true() {
        assertTrue(ValidationUtils.isValidTaxId(VALID_IPN_1));
    }

    @Test
    void isValidTaxId_validIpn2_true() {
        assertTrue(ValidationUtils.isValidTaxId(VALID_IPN_2));
    }

    @Test
    void isValidTaxId_validIpn3_true() {
        assertTrue(ValidationUtils.isValidTaxId(VALID_IPN_3));
    }

    @Test
    void isValidTaxId_null_false() {
        assertFalse(ValidationUtils.isValidTaxId(null));
    }

    @Test
    void isValidTaxId_tooShort_false() {
        assertFalse(ValidationUtils.isValidTaxId("123456789"));
    }

    @Test
    void isValidTaxId_tooLong_false() {
        assertFalse(ValidationUtils.isValidTaxId("12345678901"));
    }

    @Test
    void isValidTaxId_nonDigits_false() {
        assertFalse(ValidationUtils.isValidTaxId("123456789A"));
    }

    @Test
    void isValidTaxId_wrongCheckDigit_false() {
        // VALID_IPN_1 з підміненою останньою цифрою
        String corrupted = VALID_IPN_1.substring(0, 9) + "0";
        assertFalse(ValidationUtils.isValidTaxId(corrupted));
    }

    @Test
    void requireValidTaxId_validIpn_noException() {
        assertDoesNotThrow(() -> ValidationUtils.requireValidTaxId(VALID_IPN_1));
    }

    @Test
    void requireValidTaxId_invalid_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtils.requireValidTaxId("1234567890")); // невалідна контрольна (check=9, last=0)
    }

    // ── Суми ─────────────────────────────────────────────────────────────────

    @Test
    void requireNonNegativeAmount_zero_noException() {
        assertDoesNotThrow(() -> ValidationUtils.requireNonNegativeAmount(0.0, "amount"));
    }

    @Test
    void requireNonNegativeAmount_positive_noException() {
        assertDoesNotThrow(() -> ValidationUtils.requireNonNegativeAmount(100.0, "amount"));
    }

    @Test
    void requireNonNegativeAmount_negative_throwsException() {
        assertThrows(InvalidIncomeException.class,
                () -> ValidationUtils.requireNonNegativeAmount(-1.0, "amount"));
    }

    @Test
    void requirePositiveAmount_zero_throwsException() {
        assertThrows(InvalidIncomeException.class,
                () -> ValidationUtils.requirePositiveAmount(0.0, "amount"));
    }

    @Test
    void requirePositiveAmount_positive_noException() {
        assertDoesNotThrow(() -> ValidationUtils.requirePositiveAmount(0.01, "amount"));
    }

    // ── Платник ───────────────────────────────────────────────────────────────

    @Test
    void validateTaxPayer_valid_emptyErrors() {
        TaxPayer payer = new TaxPayer("Іван Петренко", VALID_IPN_1, 0, false, FopGroup.NONE);
        List<String> errors = ValidationUtils.validateTaxPayer(payer);
        assertTrue(errors.isEmpty(), "Очікувалась відсутність помилок, але: " + errors);
    }

    @Test
    void validateTaxPayer_null_returnsError() {
        assertFalse(ValidationUtils.validateTaxPayer(null).isEmpty());
    }

    @Test
    void validateTaxPayer_emptyName_returnsError() {
        TaxPayer payer = new TaxPayer();
        payer.setFullName("  ");
        payer.setTaxId(VALID_IPN_1);
        payer.setFopGroup(FopGroup.NONE);
        assertTrue(ValidationUtils.validateTaxPayer(payer).stream()
                .anyMatch(e -> e.contains("ПІБ")));
    }

    @Test
    void validateTaxPayer_invalidTaxId_returnsError() {
        TaxPayer payer = new TaxPayer();
        payer.setFullName("Іван Петренко");
        payer.setTaxId("1234567890"); // невалідна контрольна цифра (check=9, last=0)
        payer.setFopGroup(FopGroup.NONE);
        assertTrue(ValidationUtils.validateTaxPayer(payer).stream()
                .anyMatch(e -> e.contains("ІПН")));
    }

    @Test
    void requireValidTaxPayer_valid_noException() {
        TaxPayer payer = new TaxPayer("Іван Петренко", VALID_IPN_1, 0, false, FopGroup.NONE);
        assertDoesNotThrow(() -> ValidationUtils.requireValidTaxPayer(payer));
    }

    @Test
    void requireValidTaxPayer_invalid_throwsException() {
        TaxPayer payer = new TaxPayer();
        payer.setFullName("АБ");
        payer.setTaxId("1234567899");
        payer.setFopGroup(FopGroup.NONE);
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtils.requireValidTaxPayer(payer));
    }

    // ── Загальні ─────────────────────────────────────────────────────────────

    @Test
    void requireNonBlank_valid_noException() {
        assertDoesNotThrow(() -> ValidationUtils.requireNonBlank("значення", "field"));
    }

    @Test
    void requireNonBlank_blank_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtils.requireNonBlank("  ", "field"));
    }

    @Test
    void requireNonBlank_null_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtils.requireNonBlank(null, "field"));
    }

    @Test
    void requireInRange_inRange_noException() {
        assertDoesNotThrow(() -> ValidationUtils.requireInRange(50.0, 0.0, 100.0, "value"));
    }

    @Test
    void requireInRange_belowMin_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtils.requireInRange(-1.0, 0.0, 100.0, "value"));
    }

    @Test
    void requireInRange_aboveMax_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtils.requireInRange(101.0, 0.0, 100.0, "value"));
    }
}
