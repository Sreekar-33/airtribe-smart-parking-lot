package com.parkinglot.model;

import com.parkinglot.model.enums.SpotType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ParkingLot {

    private static volatile ParkingLot INSTANCE;

    private final String name;
    private final List<ParkingFloor> floors;

    private ParkingLot(String name, List<ParkingFloor> floors) {
        this.name = name;
        this.floors = List.copyOf(floors);
    }

    public static synchronized ParkingLot initialize(String name, List<ParkingFloor> floors) {
        if (INSTANCE != null) {
            throw new IllegalStateException("already initialized");
        }
        INSTANCE = new ParkingLot(name, floors);
        return INSTANCE;
    }

    public static ParkingLot getInstance() {
        if (INSTANCE == null) throw new IllegalStateException("not initialized");
        return INSTANCE;
    }

    // Tests need to rebuild the lot with different topologies.
    public static synchronized void reset() {
        INSTANCE = null;
    }

    public String name() { return name; }
    public List<ParkingFloor> floors() { return floors; }

    public Map<SpotType, Integer> totalAvailability() {
        Map<SpotType, Integer> total = new EnumMap<>(SpotType.class);
        for (SpotType t : SpotType.values()) total.put(t, 0);
        for (ParkingFloor f : floors) {
            f.snapshotAvailability().forEach((t, c) -> total.merge(t, c, Integer::sum));
        }
        return Collections.unmodifiableMap(total);
    }
}
