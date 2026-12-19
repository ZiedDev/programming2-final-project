package com.medicare.Services;

import com.medicare.Models.Roles.Role;
import com.medicare.Models.Roles.RoleFactory;
import com.medicare.Models.Users.User;
import com.medicare.Storage.DataStore;
import java.util.Collections;
import java.util.List;

public class UserService extends ObservableService implements UserManagement {
    private static final String DEFAULT_ADMIN_USERNAME = "admin";
    private static final String DEFAULT_ADMIN_HASHED_PASSWORD =
            "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";

    private final DataStore<User> userDataStore;
    private final List<User> users;

    public UserService() {
        this.userDataStore = new DataStore<>("users");
        this.users = userDataStore.load();
        if (users.isEmpty()) {
            seed();
        }
    }

    private void seed() {
        users.add(new User(DEFAULT_ADMIN_USERNAME, DEFAULT_ADMIN_HASHED_PASSWORD, RoleFactory.createAdministrator()));
        userDataStore.save(users);
    }

    User findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return users.stream()
                .filter(u -> username.equals(u.getUsername()))
                .findFirst()
                .orElse(null);
    }

    private User findByIdOrThrow(String userID) {
        return users.stream()
                .filter(u -> u.getId().equals(userID))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    @Override
    public List<User> getUsers() {
        return Collections.unmodifiableList(users);
    }

    @Override
    public List<User> getActiveUsers() {
        return users.stream()
                .filter(User::isActive)
                .toList();
    }

    @Override
    public List<String> getRoles() {
        return Collections.unmodifiableList(RoleFactory.getValidRoles());
    }

    @Override
    public void register(String username, String password, Role role) {
        if (username == null || username.isBlank() || password == null || password.isBlank() || role == null) {
            throw new IllegalArgumentException("Username, password, and role cannot be blank");
        }
        for (User user : users) {
            if (user.getUsername().equals(username)) {
                user.setActive(true);
                user.setPasswordHash(AuthService.hashPassword(password));
                userDataStore.save(users);
                notifyObservers();
                return;
            }
        }
        users.add(new User(username, AuthService.hashPassword(password), role));
        userDataStore.save(users);
        notifyObservers();
    }

    @Override
    public void updateRole(String userID, Role newRole) {
        User user = findByIdOrThrow(userID);
        user.setRole(newRole);
        userDataStore.save(users);
        notifyObservers();
    }

    @Override
    public void updatePassword(String userID, String newPassword) {
        User user = findByIdOrThrow(userID);
        user.setPasswordHash(AuthService.hashPassword(newPassword));
        userDataStore.save(users);
        notifyObservers();
    }

    @Override
    public void updateUsername(String userID, String newUsername) {
        if (newUsername == null || newUsername.isBlank()) {
            throw new IllegalArgumentException("Username cannot be blank");
        }
        String trimmed = newUsername.trim();
        User user = findByIdOrThrow(userID);
        boolean duplicate = users.stream()
                .anyMatch(u -> !u.getId().equals(userID) && u.getUsername().equalsIgnoreCase(trimmed));
        if (duplicate) {
            throw new IllegalArgumentException("Username already exists: " + trimmed);
        }
        user.setUsername(trimmed);
        userDataStore.save(users);
        notifyObservers();
    }

    @Override
    public void activateUser(String userID) {
        setUserActivity(userID, true);
    }

    @Override
    public void deactivateUser(String userID) {
        setUserActivity(userID, false);
    }

    private void setUserActivity(String userID, boolean state) {
        User user = findByIdOrThrow(userID);
        user.setActive(state);
        userDataStore.save(users);
        notifyObservers();
    }
}
