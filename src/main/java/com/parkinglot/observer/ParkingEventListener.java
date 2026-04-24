package com.parkinglot.observer;

@FunctionalInterface
public interface ParkingEventListener {
    void onEvent(ParkingEvent event);
}
