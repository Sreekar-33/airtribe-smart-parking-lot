package com.parkinglot.factory;

import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.enums.SpotType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ParkingLotFactory {

    private ParkingLotFactory() {}

    public record FloorSpec(int motorcycleSpots, int compactSpots, int largeSpots) {}

    public static ParkingLot create(String name, List<FloorSpec> specs) {
        List<ParkingFloor> floors = new ArrayList<>(specs.size());
        for (int i = 0; i < specs.size(); i++) {
            floors.add(buildFloor(i + 1, specs.get(i)));
        }
        return ParkingLot.initialize(name, floors);
    }

    private static ParkingFloor buildFloor(int floor, FloorSpec spec) {
        Map<SpotType, List<ParkingSpot>> byType = new EnumMap<>(SpotType.class);
        byType.put(SpotType.MOTORCYCLE, spots(floor, SpotType.MOTORCYCLE, spec.motorcycleSpots()));
        byType.put(SpotType.COMPACT,    spots(floor, SpotType.COMPACT,    spec.compactSpots()));
        byType.put(SpotType.LARGE,      spots(floor, SpotType.LARGE,      spec.largeSpots()));
        return new ParkingFloor(floor, byType);
    }

    private static List<ParkingSpot> spots(int floor, SpotType type, int count) {
        List<ParkingSpot> list = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            list.add(new ParkingSpot("F" + floor + "-" + type.name().charAt(0) + "-" + i, type, floor));
        }
        return list;
    }
}
