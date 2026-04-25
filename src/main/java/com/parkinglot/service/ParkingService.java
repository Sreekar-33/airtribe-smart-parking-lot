package com.parkinglot.service;

import com.parkinglot.allocator.SpotAllocator;
import com.parkinglot.exception.DuplicateVehicleException;
import com.parkinglot.exception.InvalidTicketException;
import com.parkinglot.exception.NoAvailableSpotException;
import com.parkinglot.model.ParkingFloor;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Payment;
import com.parkinglot.model.Ticket;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.PaymentStatus;
import com.parkinglot.observer.ParkingEvent;
import com.parkinglot.observer.ParkingEventPublisher;
import com.parkinglot.repository.TicketRepository;
import com.parkinglot.strategy.FeeStrategy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

// Facade. checkIn / checkOut are race-free because the allocator does CAS
// per spot and ticket close-out is one-shot (guarded by Ticket itself).
public final class ParkingService {

    private final ParkingLot lot;
    private final SpotAllocator allocator;
    private final FeeStrategy feeStrategy;
    private final TicketRepository tickets;
    private final ParkingEventPublisher publisher;
    private final Clock clock;

    public ParkingService(ParkingLot lot,
                          SpotAllocator allocator,
                          FeeStrategy feeStrategy,
                          TicketRepository tickets,
                          ParkingEventPublisher publisher,
                          Clock clock) {
        this.lot = lot;
        this.allocator = allocator;
        this.feeStrategy = feeStrategy;
        this.tickets = tickets;
        this.publisher = publisher;
        this.clock = clock;
    }

    public Ticket checkIn(Vehicle vehicle) {
        if (tickets.findActiveByLicensePlate(vehicle.licensePlate()).isPresent()) {
            throw new DuplicateVehicleException(vehicle.licensePlate());
        }
        Optional<ParkingSpot> claimed = allocator.allocate(lot, vehicle);
        if (claimed.isEmpty()) {
            throw new NoAvailableSpotException(vehicle.type());
        }
        ParkingSpot spot = claimed.get();
        Instant now = Instant.now(clock);
        Ticket ticket = new Ticket(vehicle, spot, now);
        tickets.save(ticket);
        publisher.publish(new ParkingEvent.VehicleEntered(vehicle, spot, now));
        return ticket;
    }

    public CheckoutReceipt checkOut(String ticketId) {
        Ticket ticket = tickets.findById(ticketId)
                .orElseThrow(() -> new InvalidTicketException(ticketId));
        if (ticket.exitTime() != null) {
            throw new InvalidTicketException(ticketId + " (already closed)");
        }

        Instant now = Instant.now(clock);
        ticket.closeOut(now);

        BigDecimal fee = feeStrategy.calculate(ticket);

        ParkingFloor floor = lot.floors().get(ticket.spot().floorNumber() - 1);
        allocator.release(floor, ticket.spot());

        ticket.markPaid();
        tickets.update(ticket);

        // TODO: persist payments through a PaymentRepository once we wire JDBC
        Payment payment = new Payment(ticket.id(), fee, PaymentStatus.COMPLETED);
        publisher.publish(new ParkingEvent.VehicleExited(ticket.vehicle(), ticket.spot(), now));
        return new CheckoutReceipt(ticket, payment);
    }

    public record CheckoutReceipt(Ticket ticket, Payment payment) {}
}
