package com.medicare.ui.core;

import java.util.function.Consumer;

import com.medicare.Services.AuthService;
import com.medicare.Exceptions.DataPersistenceException;
public class AppContext {
    private final Consumer<Route> navigator;
    private final AuthService authService;

    public AppContext(Consumer<Route> navigator) {
        this.navigator = navigator;
        try{
            this.authService = new AuthService();
        } catch (DataPersistenceException e) {
            throw new RuntimeException("Failed to initialize AuthService", e);
        }
    }

    public AuthService getAuthService() {
        return authService;
    }

    public void navigate(Route route) {
        navigator.accept(route);
    }
}
