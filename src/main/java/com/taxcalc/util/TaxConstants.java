package com.taxcalc.util;

/**
 * Податкові ставки та ліміти згідно з ПКУ України.
 * Усі числові константи — статичні фінальні поля для єдиного місця змін.
 */
public final class TaxConstants {

    private TaxConstants() {}

    // Основні ставки

    /** ПДФО: 18 % (ст. 167.1 ПКУ). */
    public static final double INCOME_TAX_RATE = 0.18;

    /**
     * Військовий збір: 5 %.
     */
    public static final double MILITARY_TAX_RATE = 0.05;

    /** Ставка ПДФО при продажу майна (2-й продаж нерухомості / 2-й продаж авто). */
    public static final double PROPERTY_SALE_TAX_RATE = 0.05;

    /** Ставка ПДФО для подарунків від сторонніх фізосіб. */
    public static final double GIFT_TAX_RATE = 0.05;

    // ФОП на спрощеній системі
    /** ЄП для 1 групи: фіксовано 10 % від прожиткового мінімуму (≈ 302 грн/міс у 2025 р.). */
    public static final double FOP_GROUP_1_MONTHLY_RATE = 302.0;

    /** ЄП для 2 групи: фіксовано 20 % від МЗП (≈ 1 600 грн/міс у 2025 р.). */
    public static final double FOP_GROUP_2_MONTHLY_RATE = 1_600.0;

    /** ЄП для 3 групи: 5 % від доходу (без ПДВ). */
    public static final double FOP_GROUP_3_RATE = 0.05;

    // Податкова соціальна пільга (ПСП)
    /**
     * Базова ПСП у 2025 р. = 50 % від прожиткового мінімуму на 1 січня (3 028 грн).
     * Базова ПСП ≈ 1 514 грн.
     */
    public static final double SOCIAL_BENEFIT_BASE = 1_514.0;

    /**
     * Граничний дохід для застосування ПСП (2,5 × прожитковий мінімум ≈ 7 570 грн).
     */
    public static final double SOCIAL_BENEFIT_INCOME_LIMIT = 7_570.0;

    // Матеріальна допомога
    /**
     * Неоподатковуваний ліміт разової матеріальної допомоги
     * (пп. 170.7.3 ПКУ): 2 × прожитковий мінімум ≈ 6 056 грн у 2025 р.
     */
    public static final double FINANCIAL_AID_NON_TAXABLE_LIMIT = 6_056.0;

    // Подарунки
    /**
     * Неоподатковуваний ліміт подарунків від фізосіб на місяць:
     * 25 % від МЗП ≈ 2 000 грн / 12 ≈ 167 грн, але на практиці
     * застосовується місячна норма 25 % МЗП. Для річного розрахунку
     * беремо 25 % × 12 = 24 000 грн.
     */
    public static final double GIFT_NON_TAXABLE_LIMIT = 2_000.0;

    // Роялті

    /**
     * Норматив документально підтверджених витрат для авторської
     * винагороди (ст. 170.3 ПКУ): 40 % від суми.
     */
    public static final double ROYALTY_EXPENSE_RATIO = 0.40;

    // Транспортний податок

    /** Фіксована річна сума транспортного податку (грн). */
    public static final double VEHICLE_TAX_FIXED_AMOUNT = 25_000.0;

    /** Мінімальний об'єм двигуна для стягнення транспортного податку (см³). */
    public static final int VEHICLE_ENGINE_VOLUME_THRESHOLD = 3_000;

    // ЄСВ (довідково, не входить до ПДФО)

    /** Ставка ЄСВ для ФОП: 22 % від МЗП (мінімальний платіж). */
    public static final double ESV_RATE = 0.22;

    /** Мінімальна заробітна плата у 2025 р. (грн). */
    public static final double MIN_SALARY_2025 = 8_000.0;

    /** Прожитковий мінімум на 1 січня 2025 р. (грн). */
    public static final double SUBSISTENCE_MINIMUM_2025 = 3_028.0;
}
