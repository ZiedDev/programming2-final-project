package com.medicare.Models.Billing;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public class Payment implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ID = UUID.randomUUID().toString();
    private String invoiceID;
    private double amount;
    private String method;
    private LocalDate paidAt;
    private String recordedBy; // Optional User ID

    public Payment(String invoiceID, double amount, String method, LocalDate paidAt, String recordedBy) {
        setInvoiceID(invoiceID);
        setAmount(amount);
        setMethod(method);
        setPaidAt(paidAt);
        setRecordedBy(recordedBy);
    }

    public String getID() {
        return ID;
    }

    public String getInvoiceID() {
        return invoiceID;
    }

    public void setInvoiceID(String invoiceID) {
        this.invoiceID = invoiceID;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Payment amount cannot be negative or invalid");
        }
        this.amount = amount;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public LocalDate getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDate paidAt) {
        this.paidAt = paidAt;
    }

    public String getRecordedBy() {
        return recordedBy;
    }

    public void setRecordedBy(String recordedBy) {
        this.recordedBy = recordedBy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Payment))
            return false;
        Payment payment = (Payment) o;
        return Objects.equals(ID, payment.ID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ID);
    }

    @Override
    public String toString() {
        return "Payment{" +
                "ID='" + ID + '\'' +
                ", invoiceID='" + invoiceID + '\'' +
                ", amount=" + amount +
                ", method='" + method + '\'' +
                ", paidAt=" + paidAt +
                ", recordedBy='" + recordedBy + '\'' +
                '}';
    }
}
