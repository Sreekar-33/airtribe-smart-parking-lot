package com.parkinglot.exception;

import com.parkinglot.model.enums.VehicleType;

public class NoAvailableSpotException extends ParkingException {
    public NoAvailableSpotException(VehicleType type) {
        super("No available spot for vehicle type: " + type);
    }
}
