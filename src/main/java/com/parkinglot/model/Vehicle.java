package com.parkinglot.model;

import com.parkinglot.model.enums.VehicleType;

import java.util.Objects;

public final class Vehicle {

    private final String licensePlate;
    private final VehicleType type;

    public Vehicle(String licensePlate, VehicleType type) {
        this.licensePlate = Objects.requireNonNull(licensePlate);
        this.type = Objects.requireNonNull(type);
    }

    public String licensePlate() { return licensePlate; }
    public VehicleType type() { return type; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicle other)) return false;
        return licensePlate.equals(other.licensePlate);
    }

    @Override
    public int hashCode() {
        return licensePlate.hashCode();
    }

    @Override
    public String toString() {
        return type + " " + licensePlate;
    }
}
