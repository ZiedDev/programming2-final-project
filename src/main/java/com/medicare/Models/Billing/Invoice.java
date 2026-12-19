package com.medicare.Models.Billing;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ID = UUID.randomUUID().toString();
    private String patientID;
    private String consultationID;
    private LocalDate releaseDate;
    private InvoiceState invoiceState;
    private List<InvoiceItem> invoiceItems; //TODO we could do it with iterator

    public Invoice(String patientID, String consultationID, LocalDate releaseDate) {
        this.invoiceItems = new ArrayList<>();
        setPatientID(patientID);
        setConsultationID(consultationID);
        setReleaseDate(releaseDate);
        setInvoiceState(InvoiceState.UNPAID);
    }

    public String getID() {
        return ID;
    }

    public String getPatientID() {
        return patientID;
    }

    public void setPatientID(String patientID) {
        this.patientID = patientID;
    }

    public String getConsultationID() {
        return consultationID;
    }

    public void setConsultationID(String consultationID) {
        this.consultationID = consultationID;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public InvoiceState getInvoiceState() {
        return invoiceState;
    }

    public void setInvoiceState(InvoiceState invoiceState) {
        this.invoiceState = invoiceState;
    }

    public List<InvoiceItem> getInvoiceItems() {
        return Collections.unmodifiableList(invoiceItems);
    }

    public void setInvoiceItems(List<InvoiceItem> invoiceItems) {
        this.invoiceItems = (invoiceItems == null) ? new ArrayList<>() : new ArrayList<>(invoiceItems);
    }

    public void addItem(InvoiceItem item) {
        if (item != null) {
            this.invoiceItems.add(item);
        }
    }

    public boolean removeItem(InvoiceItem item) {
        return this.invoiceItems.remove(item);
    }

    public double getTotalAmount() {
        double total = 0.0;
        for (InvoiceItem item : invoiceItems) {
            if (item != null) {
                total += item.getPrice();
            }
        }
        return total;
    }

    public boolean isEmpty() {
        return invoiceItems.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Invoice))
            return false;
        Invoice invoice = (Invoice) o;
        return Objects.equals(ID, invoice.ID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ID);
    }

    @Override
    public String toString() {
        return "Invoice{" +
                "ID='" + ID + '\'' +
                ", patientID='" + patientID + '\'' +
                ", consultationID='" + consultationID + '\'' +
                ", releaseDate=" + releaseDate +
                ", invoiceState=" + invoiceState +
                ", totalAmount=" + getTotalAmount() +
                ", itemCount=" + invoiceItems.size() +
                '}';
    }
}
