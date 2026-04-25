package com.parkinglot;

import com.parkinglot.allocator.BestFitAllocator;
import com.parkinglot.allocator.SpotAllocator;
import com.parkinglot.factory.ParkingLotFactory;
import com.parkinglot.factory.ParkingLotFactory.FloorSpec;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.VehicleType;
import com.parkinglot.observer.DisplayBoard;
import com.parkinglot.observer.ParkingEventPublisher;
import com.parkinglot.repository.InMemoryTicketRepository;
import com.parkinglot.repository.TicketRepository;
import com.parkinglot.service.ParkingService;
import com.parkinglot.service.ParkingService.CheckoutReceipt;
import com.parkinglot.strategy.FeeStrategy;
import com.parkinglot.strategy.TieredFeeStrategy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

public final class Main {

    public static void main(String[] args) {
        ParkingLot lot = ParkingLotFactory.create("Downtown Garage", List.of(
                new FloorSpec(2, 4, 1),
                new FloorSpec(2, 4, 1),
                new FloorSpec(0, 2, 2)
        ));

        SpotAllocator allocator = new BestFitAllocator();
        FeeStrategy fee = TieredFeeStrategy.defaults();
        TicketRepository tickets = new InMemoryTicketRepository();
        ParkingEventPublisher publisher = new ParkingEventPublisher();
        publisher.subscribe(new DisplayBoard(lot, System.out::println));

        Clock entryClock = Clock.fixed(Instant.parse("2026-04-26T09:00:00Z"), ZoneOffset.UTC);
        ParkingService gateIn = new ParkingService(lot, allocator, fee, tickets, publisher, entryClock);

        var bike = gateIn.checkIn(new Vehicle("KA-01-BIKE", VehicleType.MOTORCYCLE));
        var car  = gateIn.checkIn(new Vehicle("KA-02-CAR",  VehicleType.CAR));
        var bus  = gateIn.checkIn(new Vehicle("KA-03-BUS",  VehicleType.BUS));

        Clock exitClock = Clock.fixed(Instant.parse("2026-04-26T11:30:00Z"), ZoneOffset.UTC);
        ParkingService gateOut = new ParkingService(lot, allocator, fee, tickets, publisher, exitClock);

        CheckoutReceipt r1 = gateOut.checkOut(bike.id());
        CheckoutReceipt r2 = gateOut.checkOut(car.id());
        CheckoutReceipt r3 = gateOut.checkOut(bus.id());

        System.out.println(r1.payment());
        System.out.println(r2.payment());
        System.out.println(r3.payment());

        ParkingLot.reset();
    }
}
