package com.ticketflow.eventservice.dtos;

import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.entities.EventStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String title,
        String summary,
        String description,
        LocalDateTime date,
        String venue,
        String city,
        String category,
        BigDecimal price,
        EventAvailability availability,
        Integer remainingSeats) {

    /**
     * @param held seats currently held in booking-service, or null if unknown
     *             (booking-service unreachable).
     */
    public static EventResponse from(Event event, Integer held) {
        // Un événement est fermé si son statut est CLOSED ou CANCELLED, ou si sa date est passée
        boolean closed = event.getStatus() == EventStatus.CLOSED
                || event.getStatus() == EventStatus.CANCELLED
                || !event.getDate().isAfter(LocalDateTime.now());

        // Places restantes: null si le nombre de places réservées est inconnu
        Integer remaining = held == null ? null : Math.max(0, event.getCapacity() - held);

        EventAvailability availability = closed ? EventAvailability.CLOSED
                : remaining != null && remaining == 0 ? EventAvailability.SOLD_OUT
                : EventAvailability.AVAILABLE;

        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getSummary(),
                event.getDescription(),
                event.getDate(),
                event.getVenue(),
                event.getCity(),
                event.getCategory(),
                event.getPrice(),
                availability,
                remaining
        );
    }
}