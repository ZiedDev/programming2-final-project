package com.medicare.Models.Pharmacy;

public enum StockStatus {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock");

    private final String value;

    StockStatus(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
