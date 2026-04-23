package com.parkinglot.repository;

import com.parkinglot.model.Ticket;
import com.parkinglot.model.enums.TicketStatus;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class InMemoryTicketRepository implements TicketRepository {

    private final ConcurrentMap<String, Ticket> byId = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Ticket> activeByPlate = new ConcurrentHashMap<>();

    @Override
    public void save(Ticket ticket) {
        byId.put(ticket.id(), ticket);
        if (ticket.status() == TicketStatus.ACTIVE) {
            activeByPlate.put(ticket.vehicle().licensePlate(), ticket);
        }
    }

    @Override
    public Optional<Ticket> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<Ticket> findActiveByLicensePlate(String plate) {
        return Optional.ofNullable(activeByPlate.get(plate));
    }

    @Override
    public void update(Ticket ticket) {
        byId.put(ticket.id(), ticket);
        if (ticket.status() != TicketStatus.ACTIVE) {
            activeByPlate.remove(ticket.vehicle().licensePlate(), ticket);
        }
    }
}
