package com.parkinglot.observer;

import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;

import java.time.Instant;

public sealed interface ParkingEvent {

    Instant at();
    ParkingSpot spot();

    record VehicleEntered(Vehicle vehicle, ParkingSpot spot, Instant at) implements ParkingEvent {}
    record VehicleExited(Vehicle vehicle, ParkingSpot spot, Instant at) implements ParkingEvent {}
}
