package com.parkinglot.observer;

import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.enums.SpotType;

import java.util.Map;
import java.util.function.Consumer;

public final class DisplayBoard implements ParkingEventListener {

    private final ParkingLot lot;
    private final Consumer<String> sink;

    public DisplayBoard(ParkingLot lot, Consumer<String> sink) {
        this.lot = lot;
        this.sink = sink;
    }

    @Override
    public void onEvent(ParkingEvent event) {
        Map<SpotType, Integer> avail = lot.totalAvailability();
        StringBuilder sb = new StringBuilder("[Display] ");
        switch (event) {
            case ParkingEvent.VehicleEntered e ->
                    sb.append(e.vehicle().licensePlate()).append(" -> ").append(e.spot().id());
            case ParkingEvent.VehicleExited e ->
                    sb.append(e.vehicle().licensePlate()).append(" left ").append(e.spot().id());
        }
        sb.append(" | Free: ");
        avail.forEach((t, n) -> sb.append(t).append("=").append(n).append(" "));
        sink.accept(sb.toString().trim());
    }
}
