package com.taxcalc.util;

import com.taxcalc.model.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Граничні випадки IncomeTypeMapper.
 */
class IncomeTypeMapperEdgeCasesTest {

    private static final LocalDate NOW = LocalDate.now();

    // ── toDbType — типи майна ─────────────────────────────────────────────────

    @Test
    void toDbType_propertySaleRealEstate_returnsCorrectConstant() {
        PropertySaleIncome inc = new PropertySaleIncome(
                100_000, NOW, "desc", PropertySaleIncome.PropertyType.REAL_ESTATE, 1);
        assertEquals(IncomeTypeMapper.PROPERTY_SALE_REAL_ESTATE, IncomeTypeMapper.toDbType(inc));
    }

    @Test
    void toDbType_propertySaleVehicle_returnsCorrectConstant() {
        PropertySaleIncome inc = new PropertySaleIncome(
                100_000, NOW, "desc", PropertySaleIncome.PropertyType.VEHICLE, 1);
        assertEquals(IncomeTypeMapper.PROPERTY_SALE_VEHICLE, IncomeTypeMapper.toDbType(inc));
    }

    @Test
    void toDbType_propertySaleOther_returnsCorrectConstant() {
        PropertySaleIncome inc = new PropertySaleIncome(
                100_000, NOW, "desc", PropertySaleIncome.PropertyType.OTHER, 1);
        assertEquals(IncomeTypeMapper.PROPERTY_SALE_OTHER, IncomeTypeMapper.toDbType(inc));
    }

    @Test
    void toDbType_foreignTransfer_returnsForeignTransfer() {
        assertEquals(IncomeTypeMapper.FOREIGN_TRANSFER,
                IncomeTypeMapper.toDbType(new ForeignTransferIncome(1_000, NOW, "d", false)));
    }

    @Test
    void toDbType_financialAid_returnsFinancialAid() {
        assertEquals(IncomeTypeMapper.FINANCIAL_AID,
                IncomeTypeMapper.toDbType(new FinancialAidIncome(1_000, NOW, "d")));
    }

    // ── fromDbRow — тип майна зберігається і відновлюється правильно ──────────

    @Test
    void fromDbRow_propertySaleRealEstate_saleNumber2_correctTax() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.PROPERTY_SALE_REAL_ESTATE, 100_000, NOW, "", null, 0, 2);
        assertInstanceOf(PropertySaleIncome.class, inc);
        PropertySaleIncome psi = (PropertySaleIncome) inc;
        assertEquals(PropertySaleIncome.PropertyType.REAL_ESTATE, psi.getPropertyType());
        assertEquals(2, psi.getSaleNumberThisYear());
    }

    @Test
    void fromDbRow_propertySaleVehicle_saleNumber3_correct() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.PROPERTY_SALE_VEHICLE, 100_000, NOW, "", null, 2020, 3);
        assertInstanceOf(PropertySaleIncome.class, inc);
        PropertySaleIncome psi = (PropertySaleIncome) inc;
        assertEquals(PropertySaleIncome.PropertyType.VEHICLE, psi.getPropertyType());
        assertEquals(3, psi.getSaleNumberThisYear());
    }

    @Test
    void fromDbRow_propertySaleOther_saleNumber1_correct() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.PROPERTY_SALE_OTHER, 100_000, NOW, "", null, 0, 1);
        assertInstanceOf(PropertySaleIncome.class, inc);
        assertEquals(PropertySaleIncome.PropertyType.OTHER,
                ((PropertySaleIncome) inc).getPropertyType());
    }

    // ── fromDbRow — зворотна сумісність зі старим PROPERTY_SALE ──────────────

    @Test
    void fromDbRow_legacyPropertySale_noVehicleYear_defaultsToRealEstate() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.PROPERTY_SALE, 100_000, NOW, "", null, 0, 1);
        assertInstanceOf(PropertySaleIncome.class, inc);
        assertEquals(PropertySaleIncome.PropertyType.REAL_ESTATE,
                ((PropertySaleIncome) inc).getPropertyType());
    }

    @Test
    void fromDbRow_legacyPropertySale_withVehicleYear_detectsVehicle() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.PROPERTY_SALE, 100_000, NOW, "", null, 2022, 1);
        assertInstanceOf(PropertySaleIncome.class, inc);
        assertEquals(PropertySaleIncome.PropertyType.VEHICLE,
                ((PropertySaleIncome) inc).getPropertyType());
    }

    // ── fromDbRow — Gift граничні випадки ─────────────────────────────────────

    @Test
    void fromDbRow_gift_legalEntity_setsCorrectRelation() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.GIFT, 5_000, NOW, "LEGAL_ENTITY_desc", null, 0, 1);
        assertInstanceOf(GiftIncome.class, inc);
        assertEquals(GiftIncome.DonorRelation.LEGAL_ENTITY_OR_NON_RESIDENT,
                ((GiftIncome) inc).getDonorRelation());
    }

    @Test
    void fromDbRow_gift_nullDescription_defaultsToOtherIndividual() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.GIFT, 5_000, NOW, null, null, 0, 1);
        assertInstanceOf(GiftIncome.class, inc);
        assertEquals(GiftIncome.DonorRelation.OTHER_INDIVIDUAL,
                ((GiftIncome) inc).getDonorRelation());
    }

    // ── fromDbRow — ForeignTransfer null description ──────────────────────────

    @Test
    void fromDbRow_foreignTransfer_nullDescription_notRelative() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.FOREIGN_TRANSFER, 10_000, NOW, null, null, 0, 1);
        assertInstanceOf(ForeignTransferIncome.class, inc);
        assertFalse(((ForeignTransferIncome) inc).isFromFirstDegreeRelative());
    }

    // ── fromDbRow — VehicleTax ────────────────────────────────────────────────

    @Test
    void fromDbRow_vehicleTax_setsCorrectYear() {
        Income inc = IncomeTypeMapper.fromDbRow(
                IncomeTypeMapper.VEHICLE_TAX, 0, NOW, "Авто", null, 2022, 1);
        assertInstanceOf(VehicleTax.class, inc);
        assertEquals(2022, ((VehicleTax) inc).getVehicleYear());
    }
}