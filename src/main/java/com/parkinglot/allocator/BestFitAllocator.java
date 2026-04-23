package com.parkinglot.allocator;

import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.SpotType;

import java.util.Optional;

/**
 * Best-fit: smallest compatible spot wins, lowest floor first.
 * Lock-free — each spot is its own CAS cell. CAS losers walk to the
 * next candidate, no global lock needed.
 */
public final class BestFitAllocator implements SpotAllocator {

    @Override
    public Optional<ParkingSpot> allocate(ParkingLot lot, Vehicle vehicle) {
        for (SpotType type : vehicle.type().compatibleSpots()) {
            for (ParkingFloor floor : lot.floors()) {
                if (floor.freeCount(type) <= 0) continue;
                Optional<ParkingSpot> claimed = tryClaim(floor, type, vehicle);
                if (claimed.isPresent()) return claimed;
            }
        }
        return Optional.empty();
    }

    private Optional<ParkingSpot> tryClaim(ParkingFloor floor, SpotType type, Vehicle vehicle) {
        for (ParkingSpot spot : floor.spotsOfType(type)) {
            if (!spot.isFree()) continue;
            if (spot.tryOccupy(vehicle)) {
                floor.decrementFree(type);
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }

    @Override
    public void release(ParkingFloor floor, ParkingSpot spot) {
        if (spot.isFree()) return;
        spot.release();
        floor.incrementFree(spot.type());
    }
}
