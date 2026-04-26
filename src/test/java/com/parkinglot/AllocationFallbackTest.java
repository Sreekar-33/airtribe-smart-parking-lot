package com.parkinglot;

import com.parkinglot.allocator.BestFitAllocator;
import com.parkinglot.allocator.SpotAllocator;
import com.parkinglot.factory.ParkingLotFactory;
import com.parkinglot.factory.ParkingLotFactory.FloorSpec;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.Ticket;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.SpotType;
import com.parkinglot.model.enums.VehicleType;
import com.parkinglot.observer.ParkingEventPublisher;
import com.parkinglot.repository.InMemoryTicketRepository;
import com.parkinglot.service.ParkingService;
import com.parkinglot.strategy.HourlyFeeStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies that vehicles fall back to larger spot types when their
 * preferred size is full, and skip to the next floor when a floor is full.
 */
class AllocationFallbackTest {

    @AfterEach
    void tearDown() {
        ParkingLot.reset();
    }

    private static ParkingService svc(ParkingLot lot, String now) {
        return new ParkingService(lot,
                new BestFitAllocator(),
                HourlyFeeStrategy.defaults(),
                new InMemoryTicketRepository(),
                new ParkingEventPublisher(),
                Clock.fixed(Instant.parse(now), ZoneOffset.UTC));
    }

    @Test
    void motorcycle_falls_back_to_compact_when_motorcycle_spots_exhausted() {
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(1, 1, 1)));
        ParkingService svc = svc(lot, "2026-04-26T10:00:00Z");

        Ticket first  = svc.checkIn(new Vehicle("MC-1", VehicleType.MOTORCYCLE));
        Ticket second = svc.checkIn(new Vehicle("MC-2", VehicleType.MOTORCYCLE));

        assertEquals(SpotType.MOTORCYCLE, first.spot().type());
        assertEquals(SpotType.COMPACT, second.spot().type());
    }

    @Test
    void motorcycle_falls_back_to_large_when_motorcycle_and_compact_exhausted() {
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(0, 0, 1)));
        ParkingService svc = svc(lot, "2026-04-26T10:00:00Z");

        Ticket t = svc.checkIn(new Vehicle("MC-1", VehicleType.MOTORCYCLE));
        assertEquals(SpotType.LARGE, t.spot().type());
    }

    @Test
    void car_falls_back_to_large_when_compact_full() {
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(0, 1, 2)));
        ParkingService svc = svc(lot, "2026-04-26T10:00:00Z");

        Ticket t1 = svc.checkIn(new Vehicle("C-1", VehicleType.CAR));
        Ticket t2 = svc.checkIn(new Vehicle("C-2", VehicleType.CAR));

        assertEquals(SpotType.COMPACT, t1.spot().type());
        assertEquals(SpotType.LARGE, t2.spot().type());
    }

    @Test
    void allocator_skips_to_next_floor_when_first_is_full() {
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(0, 1, 0),
                        new FloorSpec(0, 1, 0)));
        ParkingService svc = svc(lot, "2026-04-26T10:00:00Z");

        Ticket f1 = svc.checkIn(new Vehicle("C-1", VehicleType.CAR));
        Ticket f2 = svc.checkIn(new Vehicle("C-2", VehicleType.CAR));

        assertEquals(1, f1.spot().floorNumber());
        assertEquals(2, f2.spot().floorNumber());
    }

    @Test
    void best_fit_prefers_smaller_spot_even_when_larger_is_free() {
        // Plenty of large spots, only one motorcycle spot. A motorcycle
        // must take the motorcycle spot, leaving large spots free for buses.
        ParkingLot lot = ParkingLotFactory.create("Lot",
                List.of(new FloorSpec(1, 0, 5)));
        ParkingService svc = svc(lot, "2026-04-26T10:00:00Z");

        Ticket t = svc.checkIn(new Vehicle("MC-1", VehicleType.MOTORCYCLE));
        assertEquals(SpotType.MOTORCYCLE, t.spot().type());
    }
}
