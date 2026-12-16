package com.medicare.Models.Roles;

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
        return new AdministratorRole();
    }

    public static Role createReceptionist() {
        return new ReceptionistRole();
    }

    public static Role createDoctor() {
        return new DoctorRole();
    }

    public static Role createPharmacist() {
        return new PharmacistRole();
    }

    public static Role createAccountant() {
        return new AccountantRole();
    }
}
