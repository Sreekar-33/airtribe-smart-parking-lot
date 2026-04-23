package com.parkinglot.model;

import com.parkinglot.model.enums.TicketStatus;

import java.time.Instant;
import java.util.UUID;

public final class Ticket {

    private final String id;
    private final Vehicle vehicle;
    private final ParkingSpot spot;
    private final Instant entryTime;

    private volatile Instant exitTime;
    private volatile TicketStatus status = TicketStatus.ACTIVE;

    public Ticket(Vehicle vehicle, ParkingSpot spot, Instant entryTime) {
        this.id = UUID.randomUUID().toString();
        this.vehicle = vehicle;
        this.spot = spot;
        this.entryTime = entryTime;
    }

    public String id() { return id; }
    public Vehicle vehicle() { return vehicle; }
    public ParkingSpot spot() { return spot; }
    public Instant entryTime() { return entryTime; }
    public Instant exitTime() { return exitTime; }
    public TicketStatus status() { return status; }

    public void closeOut(Instant exit) {
        if (this.exitTime != null) {
            throw new IllegalStateException("ticket " + id + " already closed");
        }
        this.exitTime = exit;
    }

    public void markPaid() {
        this.status = TicketStatus.PAID;
    }

    @Override
    public String toString() {
        return "Ticket[" + id + " " + vehicle + " " + spot.id() + " " + status + "]";
    }
}
