package com.msmepulse.model;

import java.math.BigDecimal;

public class CategoryTotal {
    private String category;
    private int count;
    private BigDecimal total = BigDecimal.ZERO;
    private int barPercent;

    public CategoryTotal() {
    }

    public CategoryTotal(String category, int count, BigDecimal total) {
        this.category = category;
        this.count = count;
        this.total = total != null ? total : BigDecimal.ZERO;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public int getBarPercent() { return barPercent; }
    public void setBarPercent(int barPercent) { this.barPercent = barPercent; }
}
