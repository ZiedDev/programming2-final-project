package com.medicare.ui.core;

import java.util.function.Consumer;

public class AppContext {
    private final Consumer<Route> navigator;

    public AppContext(Consumer<Route> navigator) {
        this.navigator = navigator;
    }

    public void navigate(Route route) {
        navigator.accept(route);
    }
}
