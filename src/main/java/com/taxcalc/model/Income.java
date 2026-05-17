package com.taxcalc.model;

import com.taxcalc.exception.InvalidIncomeException;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Абстрактний клас, що описує будь-який вид доходу фізичної особи.
 * Підкласи реалізують конкретну логіку розрахунку ПДФО та військового збору
 * відповідно до Податкового кодексу України.
 */
public abstract class Income {

    private long id;
    /** Сума доходу у гривнях. */
    private double amount;
    private LocalDate date;
    private String description;
    /** ІД платника, якому належить цей дохід. */
    private long payerId;

    protected Income() {}

    protected Income(double amount, LocalDate date, String description) {
        setAmount(amount);
        this.date = date != null ? date : LocalDate.now();
        this.description = description;
    }

    // ───── Абстрактні методи ─────

    /**
     * Розраховує суму ПДФО (або єдиного податку для ФОП) для цього доходу.
     *
     * @param payer платник, для якого виконується розрахунок
     * @return сума ПДФО / ЄП у гривнях
     */
    public abstract double calculateTax(TaxPayer payer);

    /**
     * Розраховує суму військового збору (1,5 %).
     * Для окремих видів доходів ВЗ не стягується — підклас повертає 0.
     *
     * @param payer платник
     * @return сума військового збору у гривнях
     */
    public abstract double calculateMilitaryTax(TaxPayer payer);

    /**
     * Повертає людиночитану назву типу доходу для відображення в UI.
     */
    public abstract String getIncomeTypeName();

    // ───── Загальна логіка ─────

    /** Сумарні податки (ПДФО + ВЗ). */
    public double calculateTotalTax(TaxPayer payer) {
        return calculateTax(payer) + calculateMilitaryTax(payer);
    }

    // ───── Getters / Setters ─────

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) {
        if (amount < 0) throw new InvalidIncomeException("Сума доходу не може бути від'ємною: " + amount);
        this.amount = amount;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date != null ? date : LocalDate.now(); }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getPayerId() { return payerId; }
    public void setPayerId(long payerId) { this.payerId = payerId; }

    @Override
    public String toString() {
        return getIncomeTypeName() + ": " + amount + " грн (" + date + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Income inc)) return false;
        return id != 0 && id == inc.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
