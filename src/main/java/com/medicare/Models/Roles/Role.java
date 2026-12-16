package com.medicare.Models.Roles;

import com.medicare.ui.core.Route;

import java.io.Serializable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public abstract class Role implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final Map<Route, Set<Action>> permissions;

    protected Role(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Role name cannot be blank");
        }
        this.name = name;
        this.permissions = new EnumMap<>(Route.class);
    }

    public String getName() {
        return name;
    }

    public boolean hasPermission(Route pageRoute, Action action) {
        if (pageRoute == null || action == null) {
            return false;
        }
        Set<Action> allowed = permissions.get(pageRoute);
        return allowed != null && allowed.contains(action);
    }

    public Set<Action> getPermissions(Route pageRoute) {
        if (pageRoute == null) {
            return Collections.emptySet();
        }
        Set<Action> allowed = permissions.get(pageRoute);
        return allowed == null ? Collections.emptySet() : Collections.unmodifiableSet(allowed);
    }

    public void setPermission(Route pageRoute, Action action, boolean allowed) {
        if(pageRoute == null || action == null) {
            throw new IllegalArgumentException("Page route and action cannot be null");
        }

        if (allowed) {
            Set<Action> actions = permissions.get(pageRoute);
            if (actions == null) {
                actions = EnumSet.noneOf(Action.class); // creates an empty EnumSet
                permissions.put(pageRoute, actions);
            }
            actions.add(action);
        } else {
            Set<Action> actions = permissions.get(pageRoute);
            if (actions != null) {
                actions.remove(action);
            }
        }
    }

    public void grant(Route pageRoute, Action... actions) {
        Objects.requireNonNull(actions, "Actions cannot be null");
        for (Action action : actions) {
            setPermission(pageRoute, action, true);
        }
    }

    public void grantAll(Action... actions) {
        for (Route pageRoute : Route.values()) {
            grant(pageRoute, actions);
        }
    }
    
    protected void grantReadOnly(Route... pageModules) {
        for (Route pageModule : pageModules) {
            grant(pageModule, Action.READ);
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
