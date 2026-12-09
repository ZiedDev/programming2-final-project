package com.medicare.Models.Users;

import com.medicare.Models.Roles.Role;

import java.io.Serializable;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private Role role; // [aggregates 1-1]
    // id
    // username
    // passwordHash
    // active
    // Doctor [ref -> ID, optional if DoctorRole]
}
