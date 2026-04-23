package com.parkinglot.repository;

import com.parkinglot.model.Ticket;

import java.util.Optional;

public interface TicketRepository {

    void save(Ticket ticket);

    Optional<Ticket> findById(String id);

    Optional<Ticket> findActiveByLicensePlate(String licensePlate);

    void update(Ticket ticket);
}
