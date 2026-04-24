package com.parkinglot.strategy;

import com.parkinglot.model.Ticket;
import com.parkinglot.model.enums.VehicleType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

public final class HourlyFeeStrategy implements FeeStrategy {

    private final Map<VehicleType, BigDecimal> rate;

    public HourlyFeeStrategy(Map<VehicleType, BigDecimal> rate) {
        this.rate = new EnumMap<>(rate);
        for (VehicleType t : VehicleType.values()) {
            if (!rate.containsKey(t)) throw new IllegalArgumentException("missing rate: " + t);
        }
    }

    public static HourlyFeeStrategy defaults() {
        Map<VehicleType, BigDecimal> r = new EnumMap<>(VehicleType.class);
        r.put(VehicleType.MOTORCYCLE, new BigDecimal("1.00"));
        r.put(VehicleType.CAR,        new BigDecimal("3.00"));
        r.put(VehicleType.BUS,        new BigDecimal("8.00"));
        return new HourlyFeeStrategy(r);
    }

    @Override
    public BigDecimal calculate(Ticket ticket) {
        if (ticket.exitTime() == null) {
            throw new IllegalStateException("ticket not closed");
        }
        long hours = ceilHours(Duration.between(ticket.entryTime(), ticket.exitTime()));
        return rate.get(ticket.vehicle().type())
                .multiply(BigDecimal.valueOf(hours))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static long ceilHours(Duration d) {
        if (d.isNegative() || d.isZero()) return 1;
        long mins = d.toMinutes();
        long h = mins / 60 + (mins % 60 == 0 ? 0 : 1);
        return Math.max(h, 1);
    }
}
