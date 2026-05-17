package com.taxcalc.service;

import com.taxcalc.model.Income;
import com.taxcalc.model.TaxPayer;
import com.taxcalc.model.TaxSummary;
import com.taxcalc.util.AppLogger;
import com.taxcalc.util.TaxConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * Основний сервіс розрахунку податків.
 * Делегує розрахунок ПДФО/ВЗ конкретним підкласам {@link Income}
 * та застосовує пільги платника.
 */
public class TaxCalculatorService {

    private static final AppLogger log = AppLogger.getInstance();

    /**
     * Розраховує податки для кожного доходу платника та повертає список {@link TaxSummary}.
     *
     * @param payer   платник податків
     * @param incomes список доходів за звітний рік
     * @return список рядків зведення (по одному на кожен запис доходу)
     */
    public List<TaxSummary> calculateTotalTaxes(TaxPayer payer, List<Income> incomes) {
        log.info("Розрахунок податків для: {} ({})", payer.getFullName(), payer.getFopGroup());

        List<TaxSummary> summaries = new ArrayList<>();
        for (Income income : incomes) {
            double tax      = income.calculateTax(payer);
            double military = income.calculateMilitaryTax(payer);

            // Для зарплатних доходів застосовуємо ПСП (вже вбудована в SalaryIncome.calculateTax),
            // але якщо платник пільговик — перевіряємо окремо
            if (payer.isExempt()) {
                tax      = 0;
                military = 0;
            }

            summaries.add(new TaxSummary(income, tax, military));
            log.debug("  {} → ПДФО: {}, ВЗ: {}",
                    income.getIncomeTypeName(),
                    String.format("%.2f", tax),
                    String.format("%.2f", military));
        }

        logTotals(summaries);
        return summaries;
    }

    /**
     * Розраховує загальну суму ПДФО за рік.
     */
    public double sumIncomeTax(List<TaxSummary> summaries) {
        return summaries.stream().mapToDouble(TaxSummary::getIncomeTax).sum();
    }

    /**
     * Розраховує загальну суму військового збору за рік.
     */
    public double sumMilitaryTax(List<TaxSummary> summaries) {
        return summaries.stream().mapToDouble(TaxSummary::getMilitaryTax).sum();
    }

    /**
     * Розраховує загальну суму всіх податків за рік.
     */
    public double sumTotalTax(List<TaxSummary> summaries) {
        return summaries.stream().mapToDouble(TaxSummary::getTotalTax).sum();
    }

    /**
     * Розраховує загальний чистий дохід після сплати всіх податків.
     */
    public double sumNetIncome(TaxPayer payer, List<Income> incomes, List<TaxSummary> summaries) {
        double grossTotal = incomes.stream().mapToDouble(Income::getAmount).sum();
        double taxTotal   = sumTotalTax(summaries);
        return grossTotal - taxTotal;
    }

    /**
     * Застосовує підвищену ПСП на дітей до суми вже розрахованого ПДФО.
     * Використовується як додаткова корекція для доходів, де ПСП ще не враховано
     * (наприклад, розрахунок поза {@link com.taxcalc.model.SalaryIncome}).
     * <p>
     * Формула: зменшення ПДФО = базова_ПСП × 1.5 × кількість_дітей × ставка_ПДФО,
     * оскільки ПСП зменшує базу оподаткування, а не сам податок напряму.
     *
     * @param payer         платник
     * @param calculatedTax вже розрахований ПДФО
     * @return скоригований ПДФО (не менше 0)
     */
    public double applyChildBenefits(TaxPayer payer, double calculatedTax) {
        if (payer.getChildrenCount() <= 0) return calculatedTax;
        // Підвищена ПСП зменшує оподатковувану базу на 150 % базової × кількість дітей,
        // тому економія на ПДФО = ПСП × кількість_дітей × 1.5 × ставка
        double taxReduction = TaxConstants.SOCIAL_BENEFIT_BASE * 1.5 * payer.getChildrenCount()
                              * TaxConstants.INCOME_TAX_RATE;
        double adjusted = calculatedTax - taxReduction;
        log.info("ПСП на {} дітей застосовано: -{} грн", payer.getChildrenCount(), taxReduction);
        return Math.max(0, adjusted);
    }

    // ── Приватні ─────────────────────────────────────────────────────────────

    private void logTotals(List<TaxSummary> summaries) {
        double totalTax = summaries.stream().mapToDouble(TaxSummary::getTotalTax).sum();
        log.info("Загальна сума податків: {} грн ({} записів)",
                String.format("%.2f", totalTax), summaries.size());
    }
}
