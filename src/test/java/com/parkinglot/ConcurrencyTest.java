package com.parkinglot;

import com.parkinglot.allocator.BestFitAllocator;
import com.parkinglot.allocator.SpotAllocator;
import com.parkinglot.exception.NoAvailableSpotException;
import com.parkinglot.factory.ParkingLotFactory;
import com.parkinglot.factory.ParkingLotFactory.FloorSpec;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.SpotType;
import com.parkinglot.model.enums.VehicleType;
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
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stress test: many threads racing to check in. The lot has a finite
 * number of spots — exactly that many check-ins should succeed and the
 * rest should observe {@link NoAvailableSpotException}. Counters and
 * spot occupancy must stay consistent.
 */
class ConcurrencyTest {

    @AfterEach
    void tearDown() {
        ParkingLot.reset();
    }

    @Test
    void parallel_checkins_never_double_book_a_spot() throws Exception {
        // 50 compact spots total across two floors.
        ParkingLot lot = ParkingLotFactory.create("Race", List.of(
                new FloorSpec(0, 25, 0),
                new FloorSpec(0, 25, 0)
        ));
        SpotAllocator allocator = new BestFitAllocator();
        TicketRepository tickets = new InMemoryTicketRepository();
        ParkingEventPublisher publisher = new ParkingEventPublisher();
        ParkingService svc = new ParkingService(
                lot, allocator,
                HourlyFeeStrategy.defaults(),
                tickets, publisher,
                Clock.fixed(Instant.parse("2026-04-26T10:00:00Z"), ZoneOffset.UTC));

        int threads = 200;
        ExecutorService pool = Executors.newFixedThreadPool(32);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger failures  = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            pool.submit(() -> {
                try {
                    start.await();
                    svc.checkIn(new Vehicle("CAR-" + idx, VehicleType.CAR));
                    successes.incrementAndGet();
                } catch (NoAvailableSpotException e) {
                    failures.incrementAndGet();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        // Exactly 50 succeed, 150 fail.
        assertEquals(50, successes.get());
        assertEquals(150, failures.get());

        // Free counter must be zero now.
        assertEquals(0, lot.totalAvailability().get(SpotType.COMPACT));
    }
}
