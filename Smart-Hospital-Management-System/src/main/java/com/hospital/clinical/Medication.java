package com.hospital.clinical;

import com.hospital.core.BaseEntity;
import java.math.BigDecimal;

public class Medication extends BaseEntity {

    private final String name;
    private final String category;
    private int stockQty;
    private final int reorderThreshold;
    private final BigDecimal unitPrice;

    public Medication(String medicationId,String name,String category,int stockQty,int reorderThreshold,BigDecimal unitPrice) {

        super(medicationId);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Medication name is required");
        }
        if (stockQty < 0 || reorderThreshold < 0) {
            throw new IllegalArgumentException("Stock and threshold cannot be negative");
        }
        if (unitPrice == null ||
                unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Unit price cannot be negative");
        }
        this.name = name;
        this.category = category;
        this.stockQty = stockQty;
        this.reorderThreshold = reorderThreshold;
        this.unitPrice = unitPrice;
    }

    public String getMedicationId() {
        return getId();
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public int getStockQty() {
        return stockQty;
    }

    public int getReorderThreshold() {
        return reorderThreshold;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public StockStatus getStockStatus() {

        if (stockQty == 0) {
            return StockStatus.OUT_OF_STOCK;
        }

        if (stockQty <= reorderThreshold) {
            return StockStatus.LOW_STOCK;
        }

        return StockStatus.IN_STOCK;
    }

    public void deductStock(int qty) {

        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        if (qty > stockQty) {
            throw new IllegalStateException("Insufficient medication stock");
        }
        stockQty -= qty;
    }

    public void addStock(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        stockQty = Math.addExact(stockQty, qty);
    }

    @Override
    public String toString() {
        return "Medication{" +
                "medicationId='" + getMedicationId() + '\'' +
                ", name='" + name + '\'' +
                ", category='" + category + '\'' +
                ", stockQty=" + stockQty +
                ", reorderThreshold=" + reorderThreshold +
                ", unitPrice=" + unitPrice +
                ", stockStatus=" + getStockStatus() +
                '}';
    }
}