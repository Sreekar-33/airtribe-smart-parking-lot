package com.parkinglot.allocator;

import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;

import java.util.Optional;

public interface SpotAllocator {

    Optional<ParkingSpot> allocate(ParkingLot lot, Vehicle vehicle);

    void release(ParkingFloor floor, ParkingSpot spot);
}
