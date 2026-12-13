package com.medicare.Models.Roles;

import com.medicare.ui.core.Route;

import java.util.Locale;

public final class RoleFactory {

    private RoleFactory() {
    }

    public static Role createRole(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            throw new IllegalArgumentException("Role name cannot be blank");
        }
        return switch (roleName.trim().toUpperCase(Locale.ROOT)) {
            case "ADMINISTRATOR", "ADMIN" -> createAdministrator();
            case "RECEPTIONIST" -> createReceptionist();
            case "DOCTOR" -> createDoctor();
            case "PHARMACIST" -> createPharmacist();
            case "ACCOUNTANT" -> createAccountant();
            default -> throw new IllegalArgumentException("Unknown role: " + roleName);
        };
    }

    public static Role createAdministrator() {
        Role role = new Role("Administrator");
        role.grantAll(Action.values());
        return role;
    }

    public static Role createReceptionist() {
        Role role = new Role("Receptionist");
        grantReadOnly(role, Route.HOME, Route.LOGIN, Route.DOCTORS);
        role.grant(Route.PATIENTS, Action.READ, Action.WRITE, Action.UPDATE);
        return role;
    }

    public static Role createDoctor() {
        Role role = new Role("Doctor");
        grantReadOnly(role, Route.HOME, Route.LOGIN, Route.PATIENTS, Route.DOCTORS);
        return role;
    }

    public static Role createPharmacist() {
        Role role = new Role("Pharmacist");
        grantReadOnly(role, Route.HOME, Route.LOGIN, Route.PATIENTS, Route.DOCTORS);
        return role;
    }

    public static Role createAccountant() {
        Role role = new Role("Accountant");
        grantReadOnly(role, Route.HOME, Route.LOGIN, Route.PATIENTS);
        return role;
    }

    private static void grantReadOnly(Role role, Route... pageModules) {
        for (Route pageModule : pageModules) {
            role.grant(pageModule, Action.READ);
        }
    }
}
