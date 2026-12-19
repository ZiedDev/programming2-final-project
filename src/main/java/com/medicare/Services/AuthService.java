package com.medicare.Services;

import com.medicare.Models.Roles.Role;
import com.medicare.Models.Users.User;
import com.medicare.Storage.DataStore;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Collections;
import java.util.List;
import com.medicare.Models.Roles.RoleFactory;
import com.medicare.ui.core.Route;
import com.medicare.Models.Roles.Action;

// Owns: DataStore<User>
// Handles: login, user management, role checks (PDF Sec 3 & 8)
public class AuthService extends ObservableService {
    private final DataStore<User> userDataStore;
    private final List<User> users;
    private String defaultAdminUsername = "admin"; // this might be not it's place maybe
    private String defaultAdminHashedPassword = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
    private User currentUser;

    public AuthService() {
        this.userDataStore = new DataStore<>("users");
        this.users = userDataStore.load();
        if (users.isEmpty()) {
            seed();
        }
    }

    private void seed() {
        users.add(new User(defaultAdminUsername, defaultAdminHashedPassword, RoleFactory.createAdministrator()));
        userDataStore.save(users);
    }

    public List<User> getUsers() {
        requireAuthorization(Route.USERS, Action.READ);
        return Collections.unmodifiableList(users);
    }

    public List<String> getRoles() {
        requireAuthorization(Route.USERS, Action.READ);
        return Collections.unmodifiableList(RoleFactory.getValidRoles());
    }

    private void addUser(User user) {
        requireAuthorization(Route.USERS, Action.WRITE);
        users.add(user);
        userDataStore.save(users);
        notifyObservers();
    }

    public void updateRole(String userID, Role newRole) {
        requireAuthorization(Route.USERS, Action.WRITE);
        if (currentUser != null && currentUser.getId().equals(userID)) {
            throw new IllegalStateException("You cannot change your own role");
        }
        User user = users.stream()
                .filter(u -> u.getId().equals(userID))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setRole(newRole);
        userDataStore.save(users);
        notifyObservers();
    }

    private void setUserActivity(String userID, boolean state) {
        requireAuthorization(Route.USERS, Action.UPDATE);
        User user = users.stream()
                .filter(u -> u.getId().equals(userID))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setActive(state);
        userDataStore.save(users);
        notifyObservers();
    }

    public void deactivateUser(String userID) {
        setUserActivity(userID, false);
    }

    public void activateUser(String userID) {
        setUserActivity(userID, true);
    }

    public List<User> getActiveUsers() {
        requireAuthorization(Route.USERS, Action.READ);
        return users.stream()
                .filter(u -> u.isActive())
                .toList();
    }

    public void updatePassword(String userID, String newPassword) {
        requireAuthorization(Route.USERS, Action.WRITE);
        User user = users.stream()
                .filter(u -> u.getId().equals(userID))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setPasswordHash(hashPassword(newPassword));
        userDataStore.save(users);
        notifyObservers();
    }

    public void updateUsername(String userID, String newUsername) {
        requireAuthorization(Route.USERS, Action.UPDATE);
        if (newUsername == null || newUsername.isBlank()) {
            throw new IllegalArgumentException("Username cannot be blank");
        }
        String trimmed = newUsername.trim();
        User user = users.stream()
                .filter(u -> u.getId().equals(userID))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        boolean duplicate = users.stream()
                .anyMatch(u -> !u.getId().equals(userID) && u.getUsername().equalsIgnoreCase(trimmed));
        if (duplicate) {
            throw new IllegalArgumentException("Username already exists: " + trimmed);
        }
        user.setUsername(trimmed);
        userDataStore.save(users);
        notifyObservers();
    }

    public void login(String username, String password) throws IllegalArgumentException, IllegalStateException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Username and password cannot be blank");
        }
        String hashedPassword = hashPassword(password);
        for (User user : users) {
            if (user.getUsername().equals(username) && user.getPasswordHash().equals(hashedPassword)) {
                if (!user.isActive()) {
                    throw new IllegalStateException("User account is inactive");
                }
                // Successful login
                currentUser = user;
                return;
            }
        }
        throw new IllegalArgumentException("Invalid username or password");
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void register(String username, String password, Role role) {
        requireAuthorization(Route.USERS, Action.WRITE); // Only users with WRITE permission on USER route can register
                                                         // new users
        if (username == null || username.isBlank() || password == null || password.isBlank() || role == null) {
            throw new IllegalArgumentException("Username, password, and role cannot be blank");
        }
        for (User user : users) {
            if (user.getUsername().equals(username)) {
                user.setActive(true);
                user.setPasswordHash(hashPassword(password));
                userDataStore.save(users);
                notifyObservers();
                return;
            }
        }
        String hashedPassword = hashPassword(password);
        User newUser = new User(username, hashedPassword, role);
        addUser(newUser);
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
