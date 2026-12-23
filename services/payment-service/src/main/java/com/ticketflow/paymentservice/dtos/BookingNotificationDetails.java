package com.ticketflow.paymentservice.dtos;

public record BookingNotificationDetails(
        Long bookingId,
        String clientId,
        String clientEmail,
        Long eventId,
        String eventName
) {}