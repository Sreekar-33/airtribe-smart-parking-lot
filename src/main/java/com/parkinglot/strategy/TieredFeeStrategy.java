package com.parkinglot.strategy;

import com.parkinglot.model.Ticket;
import com.parkinglot.model.enums.VehicleType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

// flat first hour, lower rate after that. matches how most urban garages bill.
public final class TieredFeeStrategy implements FeeStrategy {

    public record Tier(BigDecimal firstHour, BigDecimal subsequentHour) {}

    private final Map<VehicleType, Tier> tiers;

    public TieredFeeStrategy(Map<VehicleType, Tier> tiers) {
        this.tiers = new EnumMap<>(tiers);
        for (VehicleType t : VehicleType.values()) {
            if (!tiers.containsKey(t)) throw new IllegalArgumentException("missing tier: " + t);
        }
    }

    public static TieredFeeStrategy defaults() {
        Map<VehicleType, Tier> t = new EnumMap<>(VehicleType.class);
        t.put(VehicleType.MOTORCYCLE, new Tier(new BigDecimal("2.00"), new BigDecimal("0.50")));
        t.put(VehicleType.CAR,        new Tier(new BigDecimal("5.00"), new BigDecimal("2.00")));
        t.put(VehicleType.BUS,        new Tier(new BigDecimal("12.00"), new BigDecimal("6.00")));
        return new TieredFeeStrategy(t);
    }

    @Override
    public BigDecimal calculate(Ticket ticket) {
        if (ticket.exitTime() == null) {
            throw new IllegalStateException("ticket not closed");
        }
        long hours = ceilHours(Duration.between(ticket.entryTime(), ticket.exitTime()));
        Tier tier = tiers.get(ticket.vehicle().type());
        return tier.firstHour()
                .add(tier.subsequentHour().multiply(BigDecimal.valueOf(hours - 1)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static long ceilHours(Duration d) {
        if (d.isNegative() || d.isZero()) return 1;
        long mins = d.toMinutes();
        long h = mins / 60 + (mins % 60 == 0 ? 0 : 1);
        return Math.max(h, 1);
    }
}
