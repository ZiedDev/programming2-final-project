package com.medicare.Models.Roles;

public class AdministratorRole extends Role {
    private static final long serialVersionUID = 1L;

    public AdministratorRole() {
        super("Administrator");
        grantAll(Action.values());
    }
}
