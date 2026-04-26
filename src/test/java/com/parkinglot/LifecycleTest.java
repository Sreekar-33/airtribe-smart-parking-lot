package com.parkinglot;

import com.parkinglot.allocator.BestFitAllocator;
import com.parkinglot.exception.InvalidTicketException;
import com.parkinglot.factory.ParkingLotFactory;
import com.parkinglot.factory.ParkingLotFactory.FloorSpec;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.Ticket;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.VehicleType;
import com.parkinglot.observer.ParkingEvent;
import com.parkinglot.observer.ParkingEventPublisher;
import com.parkinglot.repository.InMemoryTicketRepository;
import com.parkinglot.repository.TicketRepository;
import com.parkinglot.service.ParkingService;
import com.parkinglot.strategy.HourlyFeeStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class LifecycleTest {

    @AfterEach
    void tearDown() {
        ParkingLot.reset();
    }

    @Test
    void same_vehicle_can_re_enter_after_checkout() {
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(0, 1, 0)));
        TicketRepository repo = new InMemoryTicketRepository();
        ParkingEventPublisher pub = new ParkingEventPublisher();
        Vehicle v = new Vehicle("RE-1", VehicleType.CAR);

        ParkingService in1 = new ParkingService(lot, new BestFitAllocator(),
                HourlyFeeStrategy.defaults(), repo, pub,
                Clock.fixed(Instant.parse("2026-04-26T10:00:00Z"), ZoneOffset.UTC));
        Ticket t1 = in1.checkIn(v);

        ParkingService out1 = new ParkingService(lot, new BestFitAllocator(),
                HourlyFeeStrategy.defaults(), repo, pub,
                Clock.fixed(Instant.parse("2026-04-26T11:00:00Z"), ZoneOffset.UTC));
        out1.checkOut(t1.id());

        // Active index should be cleared.
        assertTrue(repo.findActiveByLicensePlate("RE-1").isEmpty());

        ParkingService in2 = new ParkingService(lot, new BestFitAllocator(),
                HourlyFeeStrategy.defaults(), repo, pub,
                Clock.fixed(Instant.parse("2026-04-26T12:00:00Z"), ZoneOffset.UTC));
        Ticket t2 = in2.checkIn(v);
        assertFalse(t1.id().equals(t2.id()));
    }

    @Test
    void cannot_check_out_twice() {
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(0, 1, 0)));
        TicketRepository repo = new InMemoryTicketRepository();
        ParkingEventPublisher pub = new ParkingEventPublisher();

        ParkingService inSvc = new ParkingService(lot, new BestFitAllocator(),
                HourlyFeeStrategy.defaults(), repo, pub,
                Clock.fixed(Instant.parse("2026-04-26T10:00:00Z"), ZoneOffset.UTC));
        Ticket t = inSvc.checkIn(new Vehicle("DBL-1", VehicleType.CAR));

        ParkingService outSvc = new ParkingService(lot, new BestFitAllocator(),
                HourlyFeeStrategy.defaults(), repo, pub,
                Clock.fixed(Instant.parse("2026-04-26T11:00:00Z"), ZoneOffset.UTC));
        outSvc.checkOut(t.id());

        assertThrows(InvalidTicketException.class, () -> outSvc.checkOut(t.id()));
    }

    @Test
    void publisher_emits_entered_then_exited_events() {
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(0, 1, 0)));
        TicketRepository repo = new InMemoryTicketRepository();
        ParkingEventPublisher pub = new ParkingEventPublisher();

        List<ParkingEvent> seen = new ArrayList<>();
        pub.subscribe(seen::add);

        ParkingService inSvc = new ParkingService(lot, new BestFitAllocator(),
                HourlyFeeStrategy.defaults(), repo, pub,
                Clock.fixed(Instant.parse("2026-04-26T10:00:00Z"), ZoneOffset.UTC));
        Ticket t = inSvc.checkIn(new Vehicle("E-1", VehicleType.CAR));

        ParkingService outSvc = new ParkingService(lot, new BestFitAllocator(),
                HourlyFeeStrategy.defaults(), repo, pub,
                Clock.fixed(Instant.parse("2026-04-26T11:00:00Z"), ZoneOffset.UTC));
        outSvc.checkOut(t.id());

        assertEquals(2, seen.size());
        assertTrue(seen.get(0) instanceof ParkingEvent.VehicleEntered);
        assertTrue(seen.get(1) instanceof ParkingEvent.VehicleExited);
    }

    @Test
    void misbehaving_listener_does_not_break_publish() {
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(0, 1, 0)));
        TicketRepository repo = new InMemoryTicketRepository();
        ParkingEventPublisher pub = new ParkingEventPublisher();

        List<ParkingEvent> good = new ArrayList<>();
        pub.subscribe(e -> { throw new RuntimeException("bad listener"); });
        pub.subscribe(good::add);

        ParkingService svc = new ParkingService(lot, new BestFitAllocator(),
                HourlyFeeStrategy.defaults(), repo, pub,
                Clock.fixed(Instant.parse("2026-04-26T10:00:00Z"), ZoneOffset.UTC));
        try {
            svc.checkIn(new Vehicle("OK-1", VehicleType.CAR));
        } catch (RuntimeException e) {
            fail("Bad listener leaked exception to caller");
        }
        assertEquals(1, good.size());
    }
}
