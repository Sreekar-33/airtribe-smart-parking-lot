package com.parkinglot.model;

import com.parkinglot.model.enums.SpotType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public final class ParkingFloor {

    private final int floorNumber;
    private final Map<SpotType, List<ParkingSpot>> spotsByType;
    private final Map<SpotType, AtomicInteger> freeCount;

    public ParkingFloor(int floorNumber, Map<SpotType, List<ParkingSpot>> spotsByType) {
        this.floorNumber = floorNumber;
        this.spotsByType = new EnumMap<>(spotsByType);
        this.freeCount = new EnumMap<>(SpotType.class);
        spotsByType.forEach((t, s) -> freeCount.put(t, new AtomicInteger(s.size())));
    }

    public int floorNumber() { return floorNumber; }

    public List<ParkingSpot> spotsOfType(SpotType type) {
        return Collections.unmodifiableList(
                spotsByType.getOrDefault(type, Collections.emptyList()));
    }

    public int freeCount(SpotType type) {
        AtomicInteger c = freeCount.get(type);
        return c == null ? 0 : c.get();
    }

    public int decrementFree(SpotType type) {
        return freeCount.get(type).decrementAndGet();
    }

    public int incrementFree(SpotType type) {
        return freeCount.get(type).incrementAndGet();
    }

    public Map<SpotType, Integer> snapshotAvailability() {
        Map<SpotType, Integer> out = new EnumMap<>(SpotType.class);
        freeCount.forEach((k, v) -> out.put(k, v.get()));
        return out;
    }
}
