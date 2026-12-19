package com.medicare.Services;

import com.medicare.Models.ActivityEvent;
import com.medicare.Storage.DataStore;
import java.util.Collections;
import java.util.List;

public class ActivityLog extends ObservableService {
    private static final int MAX_EVENTS = 100;
    private static ActivityLog instance;

    private final DataStore<ActivityEvent> store;
    private final List<ActivityEvent> events;

    private ActivityLog() {
        this.store = new DataStore<>("activity");
        this.events = store.load();
    }

    public static ActivityLog getInstance() {
        if (instance == null) {
            instance = new ActivityLog();
        }
        return instance;
    }

    public void record(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        events.add(0, new ActivityEvent(message.trim()));
        while (events.size() > MAX_EVENTS) {
            events.remove(events.size() - 1);
        }
        store.save(events);
        notifyObservers();
    }

    public List<ActivityEvent> getRecent(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return Collections.unmodifiableList(events.subList(0, Math.min(limit, events.size())));
    }

    public List<ActivityEvent> getAll() {
        return Collections.unmodifiableList(events);
    }
}
