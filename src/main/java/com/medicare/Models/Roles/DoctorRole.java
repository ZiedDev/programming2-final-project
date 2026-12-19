package com.medicare.Models.Roles;

import com.medicare.ui.core.Route;

public class DoctorRole extends Role {
    private static final long serialVersionUID = 1L;

    public DoctorRole() {
        super("Doctor");
        grant(Route.CONSULTATIONS, Action.UPDATE);
        grantReadOnly(Route.HOME, Route.LOGIN, Route.PATIENTS,Route.CONSULTATIONS,Route.APPOINTMENTS, Route.DOCTORS, Route.PHARMACY);
        grant(Route.PATIENTS, Action.UPDATE);
        grant(Route.APPOINTMENTS, Action.UPDATE);
        grant(Route.QUEUE, Action.READ, Action.UPDATE);
    }
}
