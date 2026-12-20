package com.medicare.Models.Roles;

import com.medicare.ui.core.Route;

public class AccountantRole extends Role {
    private static final long serialVersionUID = 1L;

    public AccountantRole() {
        super("Accountant");
        grantReadOnly(Route.HOME, Route.LOGIN, Route.PATIENTS, Route.DOCTORS, Route.PHARMACY);
        grant(Route.BILLING, Action.values());
    }
}
