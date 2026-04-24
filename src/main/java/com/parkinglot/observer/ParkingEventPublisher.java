package com.parkinglot.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ParkingEventPublisher {

    private final List<ParkingEventListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(ParkingEventListener l) {
        listeners.add(l);
    }

    public void unsubscribe(ParkingEventListener l) {
        listeners.remove(l);
    }

    public void publish(ParkingEvent event) {
        for (ParkingEventListener l : listeners) {
            try {
                l.onEvent(event);
            } catch (RuntimeException ignored) {
                // one bad listener shouldn't break delivery to the rest
            }
        }
    }
}
