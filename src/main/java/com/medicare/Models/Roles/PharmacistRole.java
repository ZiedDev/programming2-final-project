package com.medicare.Models.Roles;

import com.medicare.ui.core.Route;

public class PharmacistRole extends Role {
    private static final long serialVersionUID = 1L;

    public PharmacistRole() {
        super("Pharmacist");
        grantReadOnly(Route.HOME, Route.LOGIN, Route.PATIENTS, Route.APPOINTMENTS, Route.DOCTORS);
        grant(Route.PHARMACY, Action.READ, Action.WRITE, Action.UPDATE, Action.DELETE);
    }
}
