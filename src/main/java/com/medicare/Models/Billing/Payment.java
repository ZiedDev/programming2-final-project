package com.medicare.Models.Billing;

import java.io.Serializable;

public class Payment implements Serializable {
    private static final long serialVersionUID = 1L;

    // id
    // Invoice [ref -> ID]
    // amount
    // method
    // paidAt
    // recordedBy (User) [ref -> ID, optional]
}
