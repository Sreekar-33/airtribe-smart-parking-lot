package com.parkinglot.model;

import com.parkinglot.model.enums.SpotType;

import java.util.concurrent.atomic.AtomicReference;

public final class ParkingSpot {

    private final String id;
    private final SpotType type;
    private final int floorNumber;

    // CAS cell so allocator can claim spots without a global lock.
    private final AtomicReference<Vehicle> occupant = new AtomicReference<>();

    public ParkingSpot(String id, SpotType type, int floorNumber) {
        this.id = id;
        this.type = type;
        this.floorNumber = floorNumber;
    }

    public String id() { return id; }
    public SpotType type() { return type; }
    public int floorNumber() { return floorNumber; }

    public boolean isFree() {
        return occupant.get() == null;
    }

    public Vehicle currentVehicle() {
        return occupant.get();
    }

    public boolean tryOccupy(Vehicle vehicle) {
        return occupant.compareAndSet(null, vehicle);
    }

    public void release() {
        occupant.set(null);
    }

    @Override
    public String toString() {
        return id + "(" + type + ")";
    }
}
