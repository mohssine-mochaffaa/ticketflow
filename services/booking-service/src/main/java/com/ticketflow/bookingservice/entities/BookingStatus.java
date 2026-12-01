package com.ticketflow.bookingservice.entities;

public enum BookingStatus {
    PENDING, CONFIRMED, CANCELLED;

    /** Does a booking in this status hold seats? */
    public boolean holdsSeats() {
        return this != CANCELLED;
    }
}