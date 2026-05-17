package com.taxcalc.model;

import com.taxcalc.util.TaxConstants;

import java.time.LocalDate;

/**
 * Транспортний податок на «розкішні» автомобілі (ст. 267 ПКУ).
 * <p>
 * Оподатковуються авто з об'ємом двигуна понад 3 000 см³ або вартістю
 * понад 375 МЗП. Сума не залежить від доходу власника —
 * це фіксований платіж 25 000 грн/рік за кожен об'єкт.
 * Вік авто: тільки з 1-го по 5-й рік випуску включно.
 */
public class VehicleTax extends Income {

    /** Рік випуску транспортного засобу. */
    private int vehicleYear;
    /** Об'єм двигуна (см³). */
    private int engineVolume;

    public VehicleTax() {}

    public VehicleTax(int vehicleYear, int engineVolume, LocalDate date, String description) {
        // Сума фіксована, тому передаємо нуль — податок рахується окремо
        super(0, date, description);
        this.vehicleYear = vehicleYear;
        this.engineVolume = engineVolume;
    }

    /** Перевіряє, чи підпадає авто під транспортний податок. */
    public boolean isSubjectToTax() {
        int currentYear = LocalDate.now().getYear();
        int ageYears = currentYear - vehicleYear;
        return ageYears >= 1 && ageYears <= 5
               && engineVolume > TaxConstants.VEHICLE_ENGINE_VOLUME_THRESHOLD;
    }

    @Override
    public double calculateTax(TaxPayer payer) {
        if (payer.isExempt()) return 0.0;
        return isSubjectToTax() ? TaxConstants.VEHICLE_TAX_FIXED_AMOUNT : 0.0;
    }

    /**
     * Для транспортного податку сума «доходу» в контексті звіту — це сума самого податку.
     * Переоприділяємо, щоб у {@code TaxSummary} відображалась коректна сума та
     * чистий дохід не ставав від'ємним.
     */
    @Override
    public double getAmount() {
        return isSubjectToTax() ? TaxConstants.VEHICLE_TAX_FIXED_AMOUNT : 0.0;
    }

    @Override
    public double calculateMilitaryTax(TaxPayer payer) {
        // Транспортний податок — місцевий, ВЗ не нараховується
        return 0.0;
    }

    @Override
    public String getIncomeTypeName() {
        return "Транспортний податок (авто " + vehicleYear + " р.в., " + engineVolume + " см³)";
    }

    public int getVehicleYear() { return vehicleYear; }
    public void setVehicleYear(int vehicleYear) { this.vehicleYear = vehicleYear; }

    public int getEngineVolume() { return engineVolume; }
    public void setEngineVolume(int engineVolume) { this.engineVolume = engineVolume; }
}
