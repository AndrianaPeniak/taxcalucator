package com.taxcalc.model;

/**
 * DTO з результатами розрахунку податків для одного запису доходу.
 * Використовується для відображення в таблиці UI та сортування/фільтрації.
 */
public class TaxSummary {

    private final Income income;
    private final double incomeTax;
    private final double militaryTax;

    public TaxSummary(Income income, double incomeTax, double militaryTax) {
        this.income      = income;
        this.incomeTax   = incomeTax;
        this.militaryTax = militaryTax;
    }

    public Income getIncome()          { return income; }
    public double getIncomeTax()       { return incomeTax; }
    public double getMilitaryTax()     { return militaryTax; }
    public double getTotalTax()        { return incomeTax + militaryTax; }
    public double getIncomeAmount()    { return income.getAmount(); }
    public String getIncomeTypeName()  { return income.getIncomeTypeName(); }

    @Override
    public String toString() {
        return String.format("%s | Сума: %.2f | ПДФО: %.2f | ВЗ: %.2f | Разом: %.2f",
                income.getIncomeTypeName(), income.getAmount(), incomeTax, militaryTax, getTotalTax());
    }
}
