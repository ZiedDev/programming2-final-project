package com.medicare.Models.Roles;

import com.medicare.ui.core.Route;

public class ReceptionistRole extends Role {
    private static final long serialVersionUID = 1L;

    public ReceptionistRole() {
        super("Receptionist");
        grantReadOnly(Route.HOME, Route.LOGIN, Route.DOCTORS);
        grant(Route.PATIENTS, Action.READ, Action.WRITE, Action.UPDATE);
        grant(Route.APPOINTMENTS, Action.READ, Action.WRITE, Action.UPDATE);
        grant(Route.QUEUE, Action.READ, Action.WRITE, Action.UPDATE);
    }
}
