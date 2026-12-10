package com.ticketflow.eventservice.dtos;

import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.entities.EventStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminEventResponse(
        Long id, String title, String summary, String description, LocalDateTime date,
        String venue, String city, String category, BigDecimal price,
        int capacity, Integer heldSeats, Integer remainingSeats, EventStatus status) {

    public static AdminEventResponse from(Event event, Integer held) {
        Integer remaining = held == null ? null : Math.max(0, event.getCapacity() - held);

        return new AdminEventResponse(
                event.getId(), event.getTitle(), event.getSummary(),
                event.getDescription(), event.getDate(), event.getVenue(), event.getCity(),
                event.getCategory(), event.getPrice(), event.getCapacity(),
                held, remaining, event.getStatus());
    }
}
