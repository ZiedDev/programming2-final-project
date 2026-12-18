package com.medicare.Models.Pharmacy;

import java.io.Serializable;
import java.util.UUID;
import com.medicare.Models.Pharmacy.StockStatus;

public class Medication implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String medicationID;
    private String name;
    private String category;
    private int stockQuantity;
    private int reorderLevel;
    private double unitPrice;
    private StockStatus stockStatus;
    private boolean active;

    public Medication(String name, String category, int stockQuantity, int reorderLevel, double unitPrice) {
        this.medicationID = UUID.randomUUID().toString();
        setName(name);
        setCategory(category);
        setStockQuantity(stockQuantity);
        setReorderLevel(reorderLevel);
        setUnitPrice(unitPrice);
        this.active = true;
        updateStockStatus();
    }

    public String getMedicationID() {
        return medicationID;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Medication name cannot be blank");
        }
        this.name = name.trim();
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category == null ? "" : category.trim();
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative");
        }
        this.stockQuantity = stockQuantity;
        updateStockStatus();
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        if (reorderLevel < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative");
        }
        this.reorderLevel = reorderLevel;
        updateStockStatus();
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        if (unitPrice < 0) {
            throw new IllegalArgumentException("Unit price cannot be negative");
        }
        this.unitPrice = unitPrice;
    }

    public StockStatus getStockStatus() {
        return stockStatus;
    }

    private void setStockStatus(StockStatus stockStatus) {
        this.stockStatus = stockStatus;
    }

    public void updateStockStatus() {
        if (getStockQuantity() <= 0) {
            setStockStatus(StockStatus.OUT_OF_STOCK);
        } else if (getStockQuantity() <= getReorderLevel()) {
            setStockStatus(StockStatus.LOW_STOCK);
        } else {
            setStockStatus(StockStatus.IN_STOCK);
        }
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return name + " (" + getStockStatus() + ")";
    }
}
