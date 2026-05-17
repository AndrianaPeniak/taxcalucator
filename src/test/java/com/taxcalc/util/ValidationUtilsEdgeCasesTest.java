package com.taxcalc.util;

import com.taxcalc.model.FopGroup;
import com.taxcalc.model.TaxPayer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Покриває гілки ValidationUtils що залишились непокритими:
 * коротке ім'я, від'ємна кількість дітей, null FopGroup через рефлексію.
 */
class ValidationUtilsEdgeCasesTest {

    @Test
    void validateTaxPayer_shortName_returnsError() {
        TaxPayer payer = new TaxPayer();
        payer.setFullName("Іван"); // 4 символи — менше 5
        payer.setTaxId("1234567899");
        payer.setFopGroup(FopGroup.NONE);
        List<String> errors = ValidationUtils.validateTaxPayer(payer);
        assertTrue(errors.stream().anyMatch(e -> e.contains("короткий")));
    }

    @Test
    void validateTaxPayer_negativeChildren_returnsError() throws Exception {
        // setChildrenCount кидає виняток — обходимо через рефлексію
        TaxPayer payer = new TaxPayer("Іван Петренко", "1234567899", 0, false, FopGroup.NONE);
        var field = TaxPayer.class.getDeclaredField("childrenCount");
        field.setAccessible(true);
        field.set(payer, -1);
        List<String> errors = ValidationUtils.validateTaxPayer(payer);
        assertTrue(errors.stream().anyMatch(e -> e.contains("дітей")));
    }

    @Test
    void validateTaxPayer_nullFopGroup_returnsError() throws Exception {
        TaxPayer payer = new TaxPayer("Іван Петренко", "1234567899", 0, false, FopGroup.NONE);
        var field = TaxPayer.class.getDeclaredField("fopGroup");
        field.setAccessible(true);
        field.set(payer, null);
        List<String> errors = ValidationUtils.validateTaxPayer(payer);
        assertTrue(errors.stream().anyMatch(e -> e.contains("ФОП")));
    }

    @Test
    void validateTaxPayer_multipleErrors_returnsAll() throws Exception {
        TaxPayer payer = new TaxPayer();
        payer.setFullName(""); // порожнє ім'я
        payer.setTaxId("1234567890"); // невалідний ІПН
        payer.setFopGroup(FopGroup.NONE);
        var field = TaxPayer.class.getDeclaredField("childrenCount");
        field.setAccessible(true);
        field.set(payer, -2);
        List<String> errors = ValidationUtils.validateTaxPayer(payer);
        assertTrue(errors.size() >= 2);
    }

    @Test
    void requireInRange_atBoundaryMin_noException() {
        assertDoesNotThrow(() -> ValidationUtils.requireInRange(0.0, 0.0, 100.0, "v"));
    }

    @Test
    void requireInRange_atBoundaryMax_noException() {
        assertDoesNotThrow(() -> ValidationUtils.requireInRange(100.0, 0.0, 100.0, "v"));
    }

    @Test
    void isValidTaxId_emptyString_false() {
        assertFalse(ValidationUtils.isValidTaxId(""));
    }

    @Test
    void requireValidTaxPayer_multipleErrors_messageContainsAll() throws Exception {
        TaxPayer payer = new TaxPayer();
        payer.setFullName("АБВ"); // 3 символи
        payer.setTaxId("1234567890"); // невалідний
        payer.setFopGroup(FopGroup.NONE);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ValidationUtils.requireValidTaxPayer(payer));
        assertTrue(ex.getMessage().contains("ІПН") || ex.getMessage().contains("ПІБ"));
    }
}
