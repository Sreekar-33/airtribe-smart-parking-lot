package com.parkinglot.exception;

public class InvalidTicketException extends ParkingException {
    public InvalidTicketException(String ticketId) {
        super("Invalid or unknown ticket: " + ticketId);
    }
}
