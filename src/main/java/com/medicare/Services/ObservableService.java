package com.medicare.Services;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public abstract class ObservableService {
    private final List<Runnable> observers = new CopyOnWriteArrayList<>();

    public void subscribe(Runnable observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void unsubscribe(Runnable observer) {
        observers.remove(observer);
    }

    protected void notifyObservers() {
        for (Runnable observer : observers) {
            observer.run();
        }
    }
}
