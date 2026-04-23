package com.parkinglot.model;

import com.parkinglot.model.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class Payment {

    private final String id = UUID.randomUUID().toString();
    private final String ticketId;
    private final BigDecimal amount;
    private final PaymentStatus status;
    private final Instant paidAt = Instant.now();

    public Payment(String ticketId, BigDecimal amount, PaymentStatus status) {
        this.ticketId = ticketId;
        this.amount = amount;
        this.status = status;
    }

    public String id() { return id; }
    public String ticketId() { return ticketId; }
    public BigDecimal amount() { return amount; }
    public Instant paidAt() { return paidAt; }
    public PaymentStatus status() { return status; }

    @Override
    public String toString() {
        return "Payment[" + ticketId + " $" + amount + " " + status + "]";
    }
}
