package com.parkinglot;

import com.parkinglot.allocator.BestFitAllocator;
import com.parkinglot.allocator.SpotAllocator;
import com.parkinglot.exception.DuplicateVehicleException;
import com.parkinglot.exception.InvalidTicketException;
import com.parkinglot.exception.NoAvailableSpotException;
import com.parkinglot.factory.ParkingLotFactory;
import com.parkinglot.factory.ParkingLotFactory.FloorSpec;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.Ticket;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.SpotType;
import com.parkinglot.model.enums.VehicleType;
import com.parkinglot.observer.ParkingEventPublisher;
import com.parkinglot.repository.InMemoryTicketRepository;
import com.parkinglot.repository.TicketRepository;
import com.parkinglot.service.ParkingService;
import com.parkinglot.service.ParkingService.CheckoutReceipt;
import com.parkinglot.strategy.HourlyFeeStrategy;
import com.parkinglot.strategy.TieredFeeStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ParkingServiceTest {

    private ParkingLot lot;
    private TicketRepository tickets;
    private ParkingEventPublisher publisher;
    private SpotAllocator allocator;

    @BeforeEach
    void setUp() {
        lot = ParkingLotFactory.create("Test Lot", List.of(new FloorSpec(1, 2, 1)));
        tickets = new InMemoryTicketRepository();
        publisher = new ParkingEventPublisher();
        allocator = new BestFitAllocator();
    }

    @AfterEach
    void tearDown() {
        ParkingLot.reset();
    }

    private ParkingService service(Instant now) {
        return new ParkingService(lot, allocator, HourlyFeeStrategy.defaults(),
                tickets, publisher, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void motorcycle_takes_motorcycle_spot_first() {
        Ticket t = service(Instant.parse("2026-04-26T10:00:00Z"))
                .checkIn(new Vehicle("MC-1", VehicleType.MOTORCYCLE));
        assertEquals(SpotType.MOTORCYCLE, t.spot().type());
    }

    @Test
    void car_takes_compact_spot_not_large() {
        Ticket t = service(Instant.parse("2026-04-26T10:00:00Z"))
                .checkIn(new Vehicle("CAR-1", VehicleType.CAR));
        assertEquals(SpotType.COMPACT, t.spot().type());
    }

    @Test
    void bus_only_fits_large_spot() {
        Ticket t = service(Instant.parse("2026-04-26T10:00:00Z"))
                .checkIn(new Vehicle("BUS-1", VehicleType.BUS));
        assertEquals(SpotType.LARGE, t.spot().type());
    }

    @Test
    void duplicate_checkin_is_rejected() {
        ParkingService svc = service(Instant.parse("2026-04-26T10:00:00Z"));
        Vehicle v = new Vehicle("DUP-1", VehicleType.CAR);
        svc.checkIn(v);
        assertThrows(DuplicateVehicleException.class, () -> svc.checkIn(v));
    }

    @Test
    void no_spot_available_throws() {
        ParkingService svc = service(Instant.parse("2026-04-26T10:00:00Z"));
        svc.checkIn(new Vehicle("BUS-A", VehicleType.BUS));
        assertThrows(NoAvailableSpotException.class,
                () -> svc.checkIn(new Vehicle("BUS-B", VehicleType.BUS)));
    }

    @Test
    void invalid_ticket_on_checkout_throws() {
        ParkingService svc = service(Instant.parse("2026-04-26T10:00:00Z"));
        assertThrows(InvalidTicketException.class, () -> svc.checkOut("nope"));
    }

    @Test
    void checkout_releases_spot_and_charges_fee() {
        ParkingService inSvc  = service(Instant.parse("2026-04-26T10:00:00Z"));
        Ticket t = inSvc.checkIn(new Vehicle("CAR-X", VehicleType.CAR));

        ParkingService outSvc = service(Instant.parse("2026-04-26T12:30:00Z"));
        CheckoutReceipt r = outSvc.checkOut(t.id());

        // 2h30m -> 3 hours @ $3 = $9
        assertEquals(new BigDecimal("9.00"), r.payment().amount());
        assertTrue(t.spot().isFree());
    }

    @Test
    void availability_updates_after_each_event() {
        ParkingService svc = service(Instant.parse("2026-04-26T10:00:00Z"));
        int beforeCompact = lot.totalAvailability().get(SpotType.COMPACT);
        Ticket t = svc.checkIn(new Vehicle("AV-1", VehicleType.CAR));
        assertEquals(beforeCompact - 1, lot.totalAvailability().get(SpotType.COMPACT));
        svc.checkOut(t.id());
        assertEquals(beforeCompact, lot.totalAvailability().get(SpotType.COMPACT));
    }

    @Test
    void tiered_strategy_first_hour_then_subsequent() {
        ParkingService inSvc = new ParkingService(lot, allocator, TieredFeeStrategy.defaults(),
                tickets, publisher,
                Clock.fixed(Instant.parse("2026-04-26T10:00:00Z"), ZoneOffset.UTC));
        Ticket t = inSvc.checkIn(new Vehicle("CAR-T", VehicleType.CAR));

        ParkingService outSvc = new ParkingService(lot, allocator, TieredFeeStrategy.defaults(),
                tickets, publisher,
                Clock.fixed(Instant.parse("2026-04-26T12:30:00Z"), ZoneOffset.UTC));
        CheckoutReceipt r = outSvc.checkOut(t.id());

        // 3h: 5 + 2*2 = 9
        assertEquals(new BigDecimal("9.00"), r.payment().amount());
        assertNotNull(r.ticket().exitTime());
    }
}
