
package com.ticketflow.bookingservice.dto;

public record BookingNotificationDetails(
        Long bookingId,
        String clientId,
        String clientEmail,
        Long eventId,
        String eventName
) {
}
