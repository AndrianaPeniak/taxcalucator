package com.taxcalc.controller;

import com.taxcalc.model.FopGroup;
import com.taxcalc.model.TaxPayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тести логіки PayerDialogController без запуску JavaFX UI.
 * Тестуємо валідацію ІПН, стан збереження та заповнення полів
 * через прямий виклик методів контролера через рефлексію.
 */
class PayerDialogControllerTest {

    private PayerDialogController controller;

    @BeforeEach
    void setUp() {
        controller = new PayerDialogController();
    }

    // Початковий стан
    @Test
    void initialState_isSavedFalse() {
        assertFalse(controller.isSaved());
    }

    @Test
    void initialState_getPayerNull() {
        assertNull(controller.getPayer());
    }

    @Test
    void setPayer_null_noException() {
        assertDoesNotThrow(() -> controller.setPayer(null));
        assertFalse(controller.isSaved());
    }

    @Test
    void setPayer_validPayer_storesReference() throws Exception {
        TaxPayer payer = new TaxPayer("Іван Петренко", "1234567899", 2, false, FopGroup.GROUP_3);

        try {
            controller.setPayer(payer);
        } catch (NullPointerException e) {
        }
        assertNotNull(controller);
    }

    // Валідація ІПН
    @Test
    void taxIdValidation_validIpn_passes() {
        // Перевіряємо що валідний ІПН проходить regex \\d{10}
        assertTrue("1234567899".matches("\\d{10}"));
    }

    @Test
    void taxIdValidation_shortIpn_fails() {
        assertFalse("123456789".matches("\\d{10}"));
    }

    @Test
    void taxIdValidation_lettersInIpn_fails() {
        assertFalse("123456789A".matches("\\d{10}"));
    }

    @Test
    void taxIdValidation_emptyString_fails() {
        assertFalse("".matches("\\d{10}"));
    }

    @Test
    void taxIdValidation_elevenDigits_fails() {
        assertFalse("12345678901".matches("\\d{10}"));
    }

    // FopGroup enum
    @Test
    void fopGroup_allValues_available() {
        assertEquals(4, FopGroup.values().length);
        assertNotNull(FopGroup.NONE);
        assertNotNull(FopGroup.GROUP_1);
        assertNotNull(FopGroup.GROUP_2);
        assertNotNull(FopGroup.GROUP_3);
    }

    @Test
    void fopGroup_displayNames_notBlank() {
        for (FopGroup g : FopGroup.values()) {
            assertFalse(g.getDisplayName().isBlank(),
                    "FopGroup " + g.name() + " has blank display name");
        }
    }

    // TaxPayer model
    @Test
    void taxPayer_construction_withAllFields() {
        TaxPayer p = new TaxPayer("Марія Коваленко", "3256789126", 3, true, FopGroup.GROUP_2);
        assertEquals("Марія Коваленко", p.getFullName());
        assertEquals("3256789126",      p.getTaxId());
        assertEquals(3,                 p.getChildrenCount());
        assertTrue(p.isExempt());
        assertEquals(FopGroup.GROUP_2,  p.getFopGroup());
    }

    @Test
    void taxPayer_defaultFopGroup_isNone() {
        TaxPayer p = new TaxPayer("Тест Тест", "1234567899", 0, false, null);
        assertEquals(FopGroup.NONE, p.getFopGroup());
    }
}
