package com.parkinglot.exception;

public class DuplicateVehicleException extends ParkingException {
    public DuplicateVehicleException(String licensePlate) {
        super("Vehicle is already inside the lot: " + licensePlate);
    }
}
