package com.taxcalc.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaxPayerTest {

    @Test
    void constructor_validArgs_createsInstance() {
        TaxPayer payer = new TaxPayer("Іван Петренко", "1234567899", 2, false, FopGroup.NONE);
        assertEquals("Іван Петренко", payer.getFullName());
        assertEquals("1234567899", payer.getTaxId());
        assertEquals(2, payer.getChildrenCount());
        assertFalse(payer.isExempt());
        assertEquals(FopGroup.NONE, payer.getFopGroup());
    }

    @Test
    void constructor_nullName_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> new TaxPayer(null, "1234567899", 0, false, FopGroup.NONE));
    }

    @Test
    void constructor_nullTaxId_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> new TaxPayer("Іван", null, 0, false, FopGroup.NONE));
    }

    @Test
    void constructor_negativeChildren_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> new TaxPayer("Іван", "1234567899", -1, false, FopGroup.NONE));
    }

    @Test
    void constructor_nullFopGroup_defaultsToNone() {
        TaxPayer payer = new TaxPayer("Іван", "1234567899", 0, false, null);
        assertEquals(FopGroup.NONE, payer.getFopGroup());
    }

    @Test
    void setChildrenCount_negative_throwsException() {
        TaxPayer payer = new TaxPayer();
        assertThrows(IllegalArgumentException.class, () -> payer.setChildrenCount(-5));
    }

    @Test
    void setFopGroup_null_defaultsToNone() {
        TaxPayer payer = new TaxPayer("Іван", "1234567899", 0, false, FopGroup.GROUP_3);
        payer.setFopGroup(null);
        assertEquals(FopGroup.NONE, payer.getFopGroup());
    }

    @Test
    void equals_sameTaxId_areEqual() {
        TaxPayer p1 = new TaxPayer("Іван", "1234567899", 0, false, FopGroup.NONE);
        TaxPayer p2 = new TaxPayer("Не Іван", "1234567899", 3, true, FopGroup.GROUP_1);
        assertEquals(p1, p2);
    }

    @Test
    void equals_differentTaxId_areNotEqual() {
        TaxPayer p1 = new TaxPayer("Іван", "1234567899", 0, false, FopGroup.NONE);
        TaxPayer p2 = new TaxPayer("Іван", "9876543215", 0, false, FopGroup.NONE);
        assertNotEquals(p1, p2);
    }

    @Test
    void hashCode_sameTaxId_sameHash() {
        TaxPayer p1 = new TaxPayer("А", "1234567899", 0, false, FopGroup.NONE);
        TaxPayer p2 = new TaxPayer("Б", "1234567899", 1, true, FopGroup.GROUP_2);
        assertEquals(p1.hashCode(), p2.hashCode());
    }

    @Test
    void toString_containsNameAndTaxId() {
        TaxPayer payer = new TaxPayer("Іван Петренко", "1234567899", 0, false, FopGroup.NONE);
        String str = payer.toString();
        assertTrue(str.contains("Іван Петренко"));
        assertTrue(str.contains("1234567899"));
    }

    @Test
    void isExempt_setTrue_returnsTrue() {
        TaxPayer payer = new TaxPayer();
        payer.setExempt(true);
        assertTrue(payer.isExempt());
    }

    @Test
    void fopGroupDisplayName_notNull() {
        for (FopGroup g : FopGroup.values()) {
            assertNotNull(g.getDisplayName());
            assertFalse(g.getDisplayName().isBlank());
        }
    }
}
