package com.medicare.Services;

import com.medicare.Models.Roles.Role;
import com.medicare.Models.Users.User;
import java.util.List;

public interface UserManagement {
    List<User> getUsers();
    List<User> getActiveUsers();
    List<String> getRoles();
    void register(String username, String password, Role role);
    void updateRole(String userID, Role newRole);
    void updatePassword(String userID, String newPassword);
    void updateUsername(String userID, String newUsername);
    void activateUser(String userID);
    void deactivateUser(String userID);
    void subscribe(Runnable observer);
    void unsubscribe(Runnable observer);
}
