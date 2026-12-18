package com.medicare.Models.Roles;

import java.util.Locale;
import java.util.List;
public final class RoleFactory {
    private static final List<String> validRoles = List.of("ADMINISTRATOR", "RECEPTIONIST", "DOCTOR", "PHARMACIST", "ACCOUNTANT");
    private RoleFactory() {
    }

    public static Role createRole(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            throw new IllegalArgumentException("Role name cannot be blank");
        }
        if (!validRoles.contains(roleName.trim().toUpperCase())) {
            throw new IllegalArgumentException("Invalid role: " + roleName);
        }
        return switch (roleName.trim().toUpperCase()) {
            case "ADMINISTRATOR" -> createAdministrator();
            case "RECEPTIONIST" -> createReceptionist();
            case "DOCTOR" -> createDoctor();
            case "PHARMACIST" -> createPharmacist();
            case "ACCOUNTANT" -> createAccountant();
            default -> throw new IllegalArgumentException("Unknown role: " + roleName);
        };
    }

    public static List<String> getValidRoles() {
        return validRoles;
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
