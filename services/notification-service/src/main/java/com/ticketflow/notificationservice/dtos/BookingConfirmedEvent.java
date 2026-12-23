
package com.ticketflow.notificationservice.dtos;

import java.time.Instant;

public record BookingConfirmedEvent(
        String messageId,
        Long paymentId,
        Long bookingId,
        String clientId,
        String clientEmail,
        Long eventId,
        String eventName,
        Instant confirmedAt
) {}
