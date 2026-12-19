package com.medicare.Services;

import com.medicare.Models.Roles.Action;
import com.medicare.Models.Users.User;
import com.medicare.ui.core.Route;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

public class AuthService extends ObservableService {
    private final UserService userService;
    private User currentUser;

    public AuthService(UserService userService) {
        this.userService = Objects.requireNonNull(userService, "UserService cannot be null");
    }

    public void login(String username, String password) throws IllegalArgumentException, IllegalStateException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Username and password cannot be blank");
        }
        String hashedPassword = hashPassword(password);
        User user = userService.findByUsername(username);
        if (user != null && user.getPasswordHash().equals(hashedPassword)) {
            if (!user.isActive()) {
                throw new IllegalStateException("User account is inactive");
            }
            currentUser = user;
            notifyObservers();
            return;
        }
        throw new IllegalArgumentException("Invalid username or password");
    }

    public void logout() {
        currentUser = null;
        notifyObservers();
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void requireAuthorization(Route route, Action action) {
        if (currentUser == null) {
            throw new IllegalStateException("No user is currently logged in");
        }
        if (!currentUser.getRole().hasPermission(route, action) || !currentUser.isActive()) {
            throw new SecurityException("Current user does not have permission to perform this action");
        }
    }

    public static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(password.getBytes());
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }
}
