package com.ticketflow.eventservice.dtos;

import com.ticketflow.eventservice.entities.Event;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;

public record EventBookingView(Long id, String title, String status,
                               Instant startsAt, int capacity, BigDecimal price) {

    public static EventBookingView from(Event e, ZoneId zone) {
        return new EventBookingView(e.getId(), e.getTitle(), e.getStatus().name(),
                e.getDate().atZone(zone).toInstant(), e.getCapacity(), e.getPrice());
    }
}
