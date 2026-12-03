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
        int remainingSeats) {

    public static EventResponse from(Event event) {
        // Un événement est fermé si:
        // - Son statut est CLOSED ou CANCELLED
        // - Sa date est déjà passée
        boolean closed = event.getStatus() == EventStatus.CLOSED
                || event.getStatus() == EventStatus.CANCELLED
                || !event.getDate().isAfter(LocalDateTime.now());

        // Calcul des places restantes
        int remaining = Math.max(0, event.getCapacity() - event.getBookedSeats());

        // Détermination de la disponibilité
        EventAvailability availability = closed ? EventAvailability.CLOSED
                : remaining == 0 ? EventAvailability.SOLD_OUT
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