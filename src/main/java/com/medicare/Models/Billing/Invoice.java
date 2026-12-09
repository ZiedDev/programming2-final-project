package com.medicare.Models.Billing;

import java.io.Serializable;

public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;

    // ID
    // Patient
    // date
    // InvoiceState
    // List<InvoiceItem>

    // subtotal     (DERIVED)
    // discount
    // total        (DERIVED)  
    // paid
    // remaining    (DERIVED)
    // List<Payment>
}
