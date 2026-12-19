package com.medicare.Services;

import com.medicare.Models.Roles.Action;
import com.medicare.Models.Roles.Role;
import com.medicare.Models.Users.User;
import com.medicare.ui.core.Route;
import java.util.List;

public class ProtectedUserService implements UserManagement {
    private final UserService realService;
    private final AuthService authService;

    public ProtectedUserService(UserService realService, AuthService authService) {
        this.realService = realService;
        this.authService = authService;
    }

    @Override
    public List<User> getUsers() {
        authService.requireAuthorization(Route.USERS, Action.READ);
        return realService.getUsers();
    }

    @Override
    public List<User> getActiveUsers() {
        authService.requireAuthorization(Route.USERS, Action.READ);
        return realService.getActiveUsers();
    }

    @Override
    public List<String> getRoles() {
        authService.requireAuthorization(Route.USERS, Action.READ);
        return realService.getRoles();
    }

    @Override
    public void register(String username, String password, Role role) {
        authService.requireAuthorization(Route.USERS, Action.WRITE);
        realService.register(username, password, role);
    }

    @Override
    public void updateRole(String userID, Role newRole) {
        authService.requireAuthorization(Route.USERS, Action.WRITE);
        User current = authService.getCurrentUser();
        if (current != null && current.getId().equals(userID)) {
            throw new IllegalStateException("You cannot change your own role");
        }
        realService.updateRole(userID, newRole);
    }

    @Override
    public void updatePassword(String userID, String newPassword) {
        authService.requireAuthorization(Route.USERS, Action.WRITE);
        realService.updatePassword(userID, newPassword);
    }

    @Override
    public void updateUsername(String userID, String newUsername) {
        authService.requireAuthorization(Route.USERS, Action.UPDATE);
        realService.updateUsername(userID, newUsername);
    }

    @Override
    public void activateUser(String userID) {
        authService.requireAuthorization(Route.USERS, Action.UPDATE);
        realService.activateUser(userID);
    }

    @Override
    public void deactivateUser(String userID) {
        authService.requireAuthorization(Route.USERS, Action.UPDATE);
        realService.deactivateUser(userID);
    }

    @Override
    public void subscribe(Runnable observer) {
        realService.subscribe(observer);
    }

    @Override
    public void unsubscribe(Runnable observer) {
        realService.unsubscribe(observer);
    }
}
