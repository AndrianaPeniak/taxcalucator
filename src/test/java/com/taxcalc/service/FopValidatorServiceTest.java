package com.taxcalc.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FopValidatorServiceTest {

    private FopValidatorService validator;

    @BeforeEach
    void setUp() {
        validator = new FopValidatorService();
    }

    @Test
    void allowedKved_itDevelopment_returnsTrue() {
        assertTrue(validator.isKvedAllowedForSimplifiedSystem("62.01"));
        assertTrue(validator.isKvedAllowedForSimplifiedSystem("73.11"));
    }

    @Test
    void forbiddenKved_financialActivities_returnsFalse() {
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("64.19"));
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("65.11"));
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("66.12"));
    }

    @Test
    void forbiddenKved_miningActivities_returnsFalse() {
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("05.10"));
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("06.10"));
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("07.10"));
    }

    @Test
    void forbiddenKved_gambling_returnsFalse() {
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("92.00"));
    }

    @Test
    void forbiddenKved_beverageProduction_returnsFalse() {
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("11.01"));
        assertFalse(validator.isKvedAllowedForSimplifiedSystem("12.00"));
    }

    @Test
    void nullKved_returnsTrue() {
        assertTrue(validator.isKvedAllowedForSimplifiedSystem(null));
    }

    @Test
    void blankKved_returnsTrue() {
        assertTrue(validator.isKvedAllowedForSimplifiedSystem("   "));
    }

    @Test
    void getForbiddenPrefixes_notNull_notEmpty() {
        assertNotNull(validator.getForbiddenKvedPrefixes());
        assertFalse(validator.getForbiddenKvedPrefixes().isEmpty());
    }
}
