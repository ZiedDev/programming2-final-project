package com.medicare.Models.Billing;

import java.io.Serializable;

public class InvoiceItem implements Serializable {
    private static final long serialVersionUID = 1L;

    // (owned by Invoice)
    // description
    // quantity
    // unitPrice
    // amount [computed: quantity * unitPrice]   (DERIVED)
}
