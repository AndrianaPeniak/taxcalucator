package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;

import java.time.LocalDate;

/**
 * Дохід від продажу майна (нерухомого або рухомого).
 * <p>
 * Нерухомість:
 *   — 1-й продаж об'єкта нерухомості на рік → 0 %
 *   — 2-й та наступні → 5 % ПДФО + 5 % ВЗ
 * Рухоме майно (автомобіль):
 *   — 1-й продаж авто на рік → 0 %
 *   — 2-й → 5 % ПДФО + 5 % ВЗ
 *   — 3-й і більше → 18 % ПДФО + 5 % ВЗ
 */
public class PropertySaleIncome extends Income {

    public enum PropertyType { REAL_ESTATE, VEHICLE, OTHER }

    private PropertyType propertyType;
    /** Порядковий номер продажу цього типу майна у поточному році (1, 2, 3+). */
    private int saleNumberThisYear;
    /** Рік випуску транспортного засобу (актуально для VEHICLE). */
    private int vehicleYear;

    public PropertySaleIncome() {}

    public PropertySaleIncome(double amount, LocalDate date, String description,
                              PropertyType propertyType, int saleNumberThisYear) {
        super(amount, date, description);
        this.propertyType = propertyType;
        this.saleNumberThisYear = saleNumberThisYear;
    }

    @Override
    public double calculateTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        double rate = resolveIncomeTaxRate();
        return getAmount() * rate;
    }

    @Override
    public double calculateMilitaryTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        // ВЗ не нараховується тільки якщо ПДФО = 0
        if (resolveIncomeTaxRate() == 0) return 0.0;
        return getAmount() * TaxConstants.MILITARY_TAX_RATE;
    }

    private double resolveIncomeTaxRate() {
        return switch (propertyType) {
            case REAL_ESTATE -> saleNumberThisYear == 1 ? 0.0 : TaxConstants.PROPERTY_SALE_TAX_RATE;
            case VEHICLE -> switch (saleNumberThisYear) {
                case 1 -> 0.0;
                case 2 -> TaxConstants.PROPERTY_SALE_TAX_RATE;
                default -> TaxConstants.INCOME_TAX_RATE;
            };
            case OTHER -> TaxConstants.INCOME_TAX_RATE;
        };
    }

    @Override
    public String getIncomeTypeName() {
        String type = switch (propertyType) {
            case REAL_ESTATE -> "нерухомість";
            case VEHICLE     -> "транспортний засіб";
            case OTHER       -> "інше майно";
        };
        return "Продаж майна (" + type + ", продаж №" + saleNumberThisYear + ")";
    }

    public PropertyType getPropertyType() { return propertyType; }
    public void setPropertyType(PropertyType propertyType) { this.propertyType = propertyType; }

    public int getSaleNumberThisYear() { return saleNumberThisYear; }
    public void setSaleNumberThisYear(int saleNumberThisYear) { this.saleNumberThisYear = saleNumberThisYear; }

    public int getVehicleYear() { return vehicleYear; }
    public void setVehicleYear(int vehicleYear) { this.vehicleYear = vehicleYear; }
}
