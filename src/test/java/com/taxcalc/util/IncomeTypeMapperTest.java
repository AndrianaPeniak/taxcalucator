package com.taxcalc.util;

import com.taxcalc.model.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class IncomeTypeMapperTest {

    private static final LocalDate NOW = LocalDate.now();

    // ── toDbType ──────────────────────────────────────────────────────────────

    @Test
    void toDbType_primarySalary_returnsSalaryPrimary() {
        assertEquals(IncomeTypeMapper.SALARY_PRIMARY,
                IncomeTypeMapper.toDbType(new SalaryIncome(1, NOW, "", true)));
    }

    @Test
    void toDbType_secondarySalary_returnsSalarySecondary() {
        assertEquals(IncomeTypeMapper.SALARY_SECONDARY,
                IncomeTypeMapper.toDbType(new SalaryIncome(1, NOW, "", false)));
    }

    @Test
    void toDbType_royalty_returnsRoyalty() {
        assertEquals(IncomeTypeMapper.ROYALTY,
                IncomeTypeMapper.toDbType(new RoyaltyIncome(1, NOW, "")));
    }

    @Test
    void toDbType_gift_returnsGift() {
        assertEquals(IncomeTypeMapper.GIFT,
                IncomeTypeMapper.toDbType(new GiftIncome(1, NOW, "",
                        GiftIncome.DonorRelation.OTHER_INDIVIDUAL)));
    }

    @Test
    void toDbType_fop_returnsFop() {
        assertEquals(IncomeTypeMapper.FOP,
                IncomeTypeMapper.toDbType(new FopIncome(1, NOW, "", "62.01")));
    }

    @Test
    void toDbType_vehicleTax_returnsVehicleTax() {
        assertEquals(IncomeTypeMapper.VEHICLE_TAX,
                IncomeTypeMapper.toDbType(new VehicleTax(2022, 3500, NOW, "")));
    }

    @Test
    void toDbType_financialAid_returnsFinancialAid() {
        assertEquals(IncomeTypeMapper.FINANCIAL_AID,
                IncomeTypeMapper.toDbType(new FinancialAidIncome(1, NOW, "")));
    }

    @Test
    void toDbType_foreignTransfer_returnsForeignTransfer() {
        assertEquals(IncomeTypeMapper.FOREIGN_TRANSFER,
                IncomeTypeMapper.toDbType(new ForeignTransferIncome(1, NOW, "", false)));
    }

    @Test
    void toDbType_propertySaleRealEstate_returnsCorrectType() {
        assertEquals(IncomeTypeMapper.PROPERTY_SALE_REAL_ESTATE,
                IncomeTypeMapper.toDbType(new PropertySaleIncome(1, NOW, "",
                        PropertySaleIncome.PropertyType.REAL_ESTATE, 1)));
    }

    @Test
    void toDbType_propertySaleVehicle_returnsCorrectType() {
        assertEquals(IncomeTypeMapper.PROPERTY_SALE_VEHICLE,
                IncomeTypeMapper.toDbType(new PropertySaleIncome(1, NOW, "",
                        PropertySaleIncome.PropertyType.VEHICLE, 1)));
    }

    @Test
    void toDbType_propertySaleOther_returnsCorrectType() {
        assertEquals(IncomeTypeMapper.PROPERTY_SALE_OTHER,
                IncomeTypeMapper.toDbType(new PropertySaleIncome(1, NOW, "",
                        PropertySaleIncome.PropertyType.OTHER, 1)));
    }

    // ── fromDbRow ─────────────────────────────────────────────────────────────

    @Test
    void fromDbRow_salaryPrimary_returnsSalaryIncome() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.SALARY_PRIMARY,
                50_000, NOW, "", null, 0, 1);
        assertInstanceOf(SalaryIncome.class, inc);
        assertTrue(((SalaryIncome) inc).isPrimaryEmployment());
    }

    @Test
    void fromDbRow_salarySecondary_returnsSalaryIncomeNotPrimary() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.SALARY_SECONDARY,
                10_000, NOW, "", null, 0, 1);
        assertInstanceOf(SalaryIncome.class, inc);
        assertFalse(((SalaryIncome) inc).isPrimaryEmployment());
    }

    @Test
    void fromDbRow_royalty_returnsRoyaltyIncome() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.ROYALTY,
                10_000, NOW, "", null, 0, 1);
        assertInstanceOf(RoyaltyIncome.class, inc);
    }

    @Test
    void fromDbRow_fop_preservesKvedCode() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.FOP,
                100_000, NOW, "", "73.11", 0, 1);
        assertInstanceOf(FopIncome.class, inc);
        assertEquals("73.11", ((FopIncome) inc).getKvedCode());
    }

    @Test
    void fromDbRow_gift_firstDegreeRelative_correctRelation() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.GIFT,
                10_000, NOW, "FIRST_DEGREE_RELATIVE", null, 0, 1);
        assertInstanceOf(GiftIncome.class, inc);
        assertEquals(GiftIncome.DonorRelation.FIRST_DEGREE_RELATIVE,
                ((GiftIncome) inc).getDonorRelation());
    }

    @Test
    void fromDbRow_foreignTransfer_relativeFlag() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.FOREIGN_TRANSFER,
                20_000, NOW, "RELATIVE", null, 0, 1);
        assertInstanceOf(ForeignTransferIncome.class, inc);
        assertTrue(((ForeignTransferIncome) inc).isFromFirstDegreeRelative());
    }

    @Test
    void fromDbRow_propertySaleRealEstate_correctType() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.PROPERTY_SALE_REAL_ESTATE,
                200_000, NOW, "", null, 0, 2);
        assertInstanceOf(PropertySaleIncome.class, inc);
        PropertySaleIncome psi = (PropertySaleIncome) inc;
        assertEquals(PropertySaleIncome.PropertyType.REAL_ESTATE, psi.getPropertyType());
        assertEquals(2, psi.getSaleNumberThisYear());
    }

    @Test
    void fromDbRow_propertySaleVehicle_correctType() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.PROPERTY_SALE_VEHICLE,
                200_000, NOW, "", null, 2022, 3);
        assertInstanceOf(PropertySaleIncome.class, inc);
        PropertySaleIncome psi = (PropertySaleIncome) inc;
        assertEquals(PropertySaleIncome.PropertyType.VEHICLE, psi.getPropertyType());
        assertEquals(3, psi.getSaleNumberThisYear());
        assertEquals(2022, psi.getVehicleYear());
    }

    @Test
    void fromDbRow_propertySaleOther_correctType() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.PROPERTY_SALE_OTHER,
                50_000, NOW, "", null, 0, 1);
        assertInstanceOf(PropertySaleIncome.class, inc);
        assertEquals(PropertySaleIncome.PropertyType.OTHER,
                ((PropertySaleIncome) inc).getPropertyType());
    }

    @Test
    void fromDbRow_propertySale_saleNumberPreserved() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.PROPERTY_SALE_REAL_ESTATE,
                200_000, NOW, "", null, 0, 3);
        assertInstanceOf(PropertySaleIncome.class, inc);
        assertEquals(3, ((PropertySaleIncome) inc).getSaleNumberThisYear());
    }

    @Test
    void fromDbRow_unknownType_returnsFinancialAid() {
        Income inc = IncomeTypeMapper.fromDbRow("UNKNOWN_TYPE",
                1_000, NOW, "", null, 0, 1);
        assertInstanceOf(FinancialAidIncome.class, inc);
    }

    @Test
    void fromDbRow_preservesAmount() {
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.ROYALTY,
                12_345.67, NOW, "", null, 0, 1);
        assertEquals(12_345.67, inc.getAmount(), 0.01);
    }

    @Test
    void fromDbRow_preservesDate() {
        LocalDate date = LocalDate.of(2024, 6, 15);
        Income inc = IncomeTypeMapper.fromDbRow(IncomeTypeMapper.FINANCIAL_AID,
                1_000, date, "", null, 0, 1);
        assertEquals(date, inc.getDate());
    }
}