package com.parkinglot.model.enums;

import java.util.EnumSet;
import java.util.Set;

public enum VehicleType {
    // order = preferred-fit-first. Allocator scans this list for spot picking.
    MOTORCYCLE(EnumSet.of(SpotType.MOTORCYCLE, SpotType.COMPACT, SpotType.LARGE)),
    CAR(EnumSet.of(SpotType.COMPACT, SpotType.LARGE)),
    BUS(EnumSet.of(SpotType.LARGE));

    private final Set<SpotType> compatible;

    VehicleType(Set<SpotType> compatible) {
        this.compatible = compatible;
    }

    public Set<SpotType> compatibleSpots() {
        return compatible;
    }
}
