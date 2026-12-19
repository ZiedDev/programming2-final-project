package com.medicare.Models.Roles;

import com.medicare.ui.core.Route;

public class DoctorRole extends Role {
    private static final long serialVersionUID = 1L;

    public DoctorRole() {
        super("Doctor");
        grantReadOnly(Route.HOME, Route.LOGIN, Route.PATIENTS, Route.CONSULTATIONS, Route.DOCTORS, Route.PHARMACY);
        grant(Route.PATIENTS, Action.UPDATE);
        grant(Route.CONSULTATIONS, Action.UPDATE);
    }
}
