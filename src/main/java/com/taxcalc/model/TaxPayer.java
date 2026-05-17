package com.taxcalc.model;

import java.util.Objects;

/**
 * Платник податків — фізична особа.
 */
public class TaxPayer {

    private long id;
    private String fullName;
    /** Індивідуальний податковий номер (ІПН). */
    private String taxId;
    /** Кількість дітей до 18 років (впливає на ПСП). */
    private int childrenCount;
    /** Чи належить до пільгових категорій (інвалід, чорнобилець тощо). */
    private boolean isExempt;
    /** Група ФОП (або NONE, якщо загальна система). */
    private FopGroup fopGroup;

    public TaxPayer() {
        this.fopGroup = FopGroup.NONE;
    }

    public TaxPayer(String fullName, String taxId, int childrenCount,
                    boolean isExempt, FopGroup fopGroup) {
        this.fullName = Objects.requireNonNull(fullName, "ПІБ не може бути null");
        this.taxId = Objects.requireNonNull(taxId, "ІПН не може бути null");
        if (childrenCount < 0) throw new IllegalArgumentException("Кількість дітей не може бути від'ємною");
        this.childrenCount = childrenCount;
        this.isExempt = isExempt;
        this.fopGroup = fopGroup != null ? fopGroup : FopGroup.NONE;
    }

    // ───── Getters / Setters ─────

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) {
        this.fullName = Objects.requireNonNull(fullName);
    }

    public String getTaxId() { return taxId; }
    public void setTaxId(String taxId) {
        this.taxId = Objects.requireNonNull(taxId);
    }

    public int getChildrenCount() { return childrenCount; }
    public void setChildrenCount(int childrenCount) {
        if (childrenCount < 0) throw new IllegalArgumentException("Від'ємна кількість дітей");
        this.childrenCount = childrenCount;
    }

    public boolean isExempt() { return isExempt; }
    public void setExempt(boolean exempt) { isExempt = exempt; }

    public FopGroup getFopGroup() { return fopGroup; }
    public void setFopGroup(FopGroup fopGroup) {
        this.fopGroup = fopGroup != null ? fopGroup : FopGroup.NONE;
    }

    @Override
    public String toString() {
        return fullName + " (ІПН: " + taxId + ", " + fopGroup.getDisplayName() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaxPayer tp)) return false;
        return taxId.equals(tp.taxId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(taxId);
    }
}
