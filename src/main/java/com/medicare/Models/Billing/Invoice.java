package com.medicare.Models.Billing;

import java.io.Serializable;

public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;

    // ID
    // Patient [ref -> ID]
    // Consultation [ref -> ID, 0..1]
    // date
    // InvoiceState
    // List<InvoiceItem> [composes 1-*]

    // subtotal     (DERIVED)
    // discount
    // total        (DERIVED)
    // paid         (DERIVED)
    // remaining    (DERIVED)
    // List<Payment> [aggregates -> IDs]
}
