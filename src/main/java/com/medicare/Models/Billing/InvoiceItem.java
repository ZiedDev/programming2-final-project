package com.medicare.Models.Billing;

import java.io.Serializable;
import java.util.Objects;

public class InvoiceItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private double price;

    public InvoiceItem(String name, double price) {
        setName(name);
        setPrice(price);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        if (price < 0) {
            throw new IllegalArgumentException("InvoiceItem price cannot be negative or invalid");
        }
        this.price = price;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof InvoiceItem))
            return false;
        InvoiceItem that = (InvoiceItem) o;
        return Double.compare(price, that.price) == 0 && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, price);
    }

    @Override
    public String toString() {
        return "InvoiceItem{" +
                "name='" + name + '\'' +
                ", price=" + price +
                '}';
    }
}
