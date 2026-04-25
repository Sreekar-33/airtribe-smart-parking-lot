package com.parkinglot;

import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Ticket;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.SpotType;
import com.parkinglot.model.enums.VehicleType;
import com.parkinglot.strategy.FeeStrategy;
import com.parkinglot.strategy.HourlyFeeStrategy;
import com.parkinglot.strategy.TieredFeeStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeeStrategyTest {

    private static Ticket ticket(VehicleType type, String entry, String exit) {
        Vehicle v = new Vehicle("PLATE", type);
        ParkingSpot s = new ParkingSpot("S1", SpotType.COMPACT, 1);
        Ticket t = new Ticket(v, s, Instant.parse(entry));
        if (exit != null) t.closeOut(Instant.parse(exit));
        return t;
    }

    @Test
    void hourly_charges_at_least_one_hour_for_short_stays() {
        FeeStrategy fee = HourlyFeeStrategy.defaults();
        Ticket t = ticket(VehicleType.CAR,
                "2026-04-26T10:00:00Z", "2026-04-26T10:05:00Z");
        // 5 minutes -> 1 hour billed at $3
        assertEquals(new BigDecimal("3.00"), fee.calculate(t));
    }

    @Test
    void hourly_charges_per_started_hour() {
        FeeStrategy fee = HourlyFeeStrategy.defaults();
        Ticket t = ticket(VehicleType.CAR,
                "2026-04-26T10:00:00Z", "2026-04-26T11:01:00Z");
        // 1h 1min -> 2 hours -> $6
        assertEquals(new BigDecimal("6.00"), fee.calculate(t));
    }

    @Test
    void hourly_motorcycle_rate() {
        FeeStrategy fee = HourlyFeeStrategy.defaults();
        Ticket t = ticket(VehicleType.MOTORCYCLE,
                "2026-04-26T10:00:00Z", "2026-04-26T13:00:00Z");
        assertEquals(new BigDecimal("3.00"), fee.calculate(t));
    }

    @Test
    void hourly_bus_rate() {
        FeeStrategy fee = HourlyFeeStrategy.defaults();
        Ticket t = ticket(VehicleType.BUS,
                "2026-04-26T10:00:00Z", "2026-04-26T15:00:00Z");
        assertEquals(new BigDecimal("40.00"), fee.calculate(t));
    }

    @Test
    void tiered_first_hour_only() {
        FeeStrategy fee = TieredFeeStrategy.defaults();
        Ticket t = ticket(VehicleType.CAR,
                "2026-04-26T10:00:00Z", "2026-04-26T10:30:00Z");
        // 30min -> 1 hour -> first-hour rate only = $5
        assertEquals(new BigDecimal("5.00"), fee.calculate(t));
    }

    @Test
    void tiered_subsequent_hours() {
        FeeStrategy fee = TieredFeeStrategy.defaults();
        Ticket t = ticket(VehicleType.CAR,
                "2026-04-26T10:00:00Z", "2026-04-26T15:00:00Z");
        // 5h: 5.00 + 4*2.00 = 13.00
        assertEquals(new BigDecimal("13.00"), fee.calculate(t));
    }

    @Test
    void cannot_price_open_ticket() {
        FeeStrategy fee = HourlyFeeStrategy.defaults();
        Ticket t = ticket(VehicleType.CAR, "2026-04-26T10:00:00Z", null);
        assertThrows(IllegalStateException.class, () -> fee.calculate(t));
    }
}
