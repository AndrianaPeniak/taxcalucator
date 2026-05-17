package com.taxcalc.util;

import com.taxcalc.model.*;

import java.time.LocalDate;

/**
 * Утиліта для перетворення рядкового типу доходу (з БД) на конкретний підклас Income
 * та навпаки. Використовує ланцюг instanceof замість switch pattern matching,
 * щоб підтримувати Java 17 (switch patterns на non-sealed class — Java 21+).
 */
public final class IncomeTypeMapper {

    public static final String SALARY_PRIMARY          = "SALARY_PRIMARY";
    public static final String SALARY_SECONDARY        = "SALARY_SECONDARY";
    public static final String ROYALTY                 = "ROYALTY";
    /** Застарілий код — зберігається для зворотної сумісності зі старими записами БД. */
    public static final String PROPERTY_SALE           = "PROPERTY_SALE";
    public static final String PROPERTY_SALE_REAL_ESTATE = "PROPERTY_SALE_REAL_ESTATE";
    public static final String PROPERTY_SALE_VEHICLE   = "PROPERTY_SALE_VEHICLE";
    public static final String PROPERTY_SALE_OTHER     = "PROPERTY_SALE_OTHER";
    public static final String GIFT                    = "GIFT";
    public static final String FOREIGN_TRANSFER        = "FOREIGN_TRANSFER";
    public static final String FOP                     = "FOP";
    public static final String FINANCIAL_AID           = "FINANCIAL_AID";
    public static final String VEHICLE_TAX             = "VEHICLE_TAX";

    private IncomeTypeMapper() {}

    /**
     * Повертає рядковий тип доходу для збереження в БД.
     */
    public static String toDbType(Income income) {
        if (income instanceof SalaryIncome s) {
            return s.isPrimaryEmployment() ? SALARY_PRIMARY : SALARY_SECONDARY;
        } else if (income instanceof RoyaltyIncome) {
            return ROYALTY;
        } else if (income instanceof PropertySaleIncome psi) {
            return switch (psi.getPropertyType()) {
                case REAL_ESTATE -> PROPERTY_SALE_REAL_ESTATE;
                case VEHICLE     -> PROPERTY_SALE_VEHICLE;
                case OTHER       -> PROPERTY_SALE_OTHER;
            };
        } else if (income instanceof GiftIncome) {
            return GIFT;
        } else if (income instanceof ForeignTransferIncome) {
            return FOREIGN_TRANSFER;
        } else if (income instanceof FopIncome) {
            return FOP;
        } else if (income instanceof VehicleTax) {
            return VEHICLE_TAX;
        } else if (income instanceof FinancialAidIncome) {
            return FINANCIAL_AID;
        }
        return income.getClass().getSimpleName().toUpperCase();
    }

    /**
     * Відновлює об'єкт Income із рядкових полів, прочитаних з БД.
     *
     * @param saleNumber  порядковий номер продажу майна у поточному році (для PropertySaleIncome)
     */
    public static Income fromDbRow(String incomeType, double amount, LocalDate date,
                                   String description, String kvedCode,
                                   int vehicleYear, int saleNumber) {
        return switch (incomeType) {
            case SALARY_PRIMARY          -> new SalaryIncome(amount, date, description, true);
            case SALARY_SECONDARY        -> new SalaryIncome(amount, date, description, false);
            case ROYALTY                 -> new RoyaltyIncome(amount, date, description);
            // Нові окремі типи для кожного виду майна
            case PROPERTY_SALE_REAL_ESTATE -> {
                PropertySaleIncome inc = new PropertySaleIncome(amount, date, description,
                        PropertySaleIncome.PropertyType.REAL_ESTATE, saleNumber);
                yield inc;
            }
            case PROPERTY_SALE_VEHICLE   -> {
                PropertySaleIncome inc = new PropertySaleIncome(amount, date, description,
                        PropertySaleIncome.PropertyType.VEHICLE, saleNumber);
                inc.setVehicleYear(vehicleYear);
                yield inc;
            }
            case PROPERTY_SALE_OTHER     -> {
                PropertySaleIncome inc = new PropertySaleIncome(amount, date, description,
                        PropertySaleIncome.PropertyType.OTHER, saleNumber);
                yield inc;
            }
            // Зворотна сумісність зі старими записами БД (legacy тип)
            case PROPERTY_SALE           -> buildPropertySale(amount, date, description, vehicleYear, saleNumber);
            case GIFT                    -> buildGift(amount, date, description);
            case FOREIGN_TRANSFER        -> buildForeignTransfer(amount, date, description);
            case FOP                     -> new FopIncome(amount, date, description, kvedCode);
            case VEHICLE_TAX             -> new VehicleTax(vehicleYear,
                                               TaxConstants.VEHICLE_ENGINE_VOLUME_THRESHOLD + 1,
                                               date, description);
            default                      -> new FinancialAidIncome(amount, date, description);
        };
    }

    // ── Приватні фабрики ──────────────────────────────────────────────────────

    private static PropertySaleIncome buildPropertySale(double amount, LocalDate date,
                                                         String description,
                                                         int vehicleYear, int saleNumber) {
        PropertySaleIncome.PropertyType type = vehicleYear > 0
                ? PropertySaleIncome.PropertyType.VEHICLE
                : PropertySaleIncome.PropertyType.REAL_ESTATE;
        PropertySaleIncome inc = new PropertySaleIncome(amount, date, description, type, saleNumber);
        inc.setVehicleYear(vehicleYear);
        return inc;
    }

    private static GiftIncome buildGift(double amount, LocalDate date, String description) {
        GiftIncome.DonorRelation rel = GiftIncome.DonorRelation.OTHER_INDIVIDUAL;
        if (description != null) {
            if (description.contains("FIRST_DEGREE"))
                rel = GiftIncome.DonorRelation.FIRST_DEGREE_RELATIVE;
            else if (description.contains("LEGAL_ENTITY"))
                rel = GiftIncome.DonorRelation.LEGAL_ENTITY_OR_NON_RESIDENT;
        }
        return new GiftIncome(amount, date, description, rel);
    }

    private static ForeignTransferIncome buildForeignTransfer(double amount, LocalDate date,
                                                               String description) {
        boolean relative = description != null && description.contains("RELATIVE");
        return new ForeignTransferIncome(amount, date, description, relative);
    }

}
