package com.ticketflow.eventservice.services;

import com.ticketflow.eventservice.dtos.AdminEventResponse;
import com.ticketflow.eventservice.dtos.EventRequest;
import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.exceptions.EventNotFoundException;
import com.ticketflow.eventservice.helpers.SeatCounts;
import com.ticketflow.eventservice.repos.EventRepo;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminEventService {

    // "bookedSeats" removed: that column is no longer maintained
    private static final Set<String> SORT_FIELDS = Set.of(
            "id", "title", "date", "venue", "city", "category", "price", "status", "capacity");

    private final EventRepo repo;
    private final SeatCounts seatCounts;

    public AdminEventService(EventRepo repo, SeatCounts seatCounts) {
        this.repo = repo;
        this.seatCounts = seatCounts;
    }

    // No class-level @Transactional: the Feign call must not hold a database connection.
    public Page<AdminEventResponse> list(Pageable pageable) {
        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("La taille maximale d’une page est de 100 événements.");
        }
        if (pageable.getSort().stream().anyMatch(order -> !SORT_FIELDS.contains(order.getProperty()))) {
            throw new IllegalArgumentException("Le champ de tri demandé n’est pas pris en charge.");
        }
        Page<Event> page = repo.findAll(pageable);
        Map<Long, Integer> held = seatCounts.held(page.getContent().stream().map(Event::getId).toList());
        return page.map(e -> AdminEventResponse.from(e, held.get(e.getId())));
    }

    @Transactional
    public AdminEventResponse create(EventRequest request) {
        Event event = Event.draft(request.title(), request.summary(), request.description(),
                request.date(), request.venue(), request.city(), request.category(),
                request.price(), request.capacity());
        return AdminEventResponse.from(repo.save(event), 0); // a new event has nothing held
    }

    @Transactional
    public AdminEventResponse publish(Long id) {
        Event event = repo.findById(id).orElseThrow(() -> new EventNotFoundException(id));
        event.publish(LocalDateTime.now());
        return AdminEventResponse.from(event, heldFor(id));
    }

    @Transactional
    public AdminEventResponse update(Long id, EventRequest request) {
        Event event = repo.findById(id).orElseThrow(() -> new EventNotFoundException(id));

        Integer held = heldFor(id);
        if (held == null) {
            // fail closed: we cannot verify that the new capacity is high enough
            throw new IllegalStateException("Seat counts unavailable, please retry later.");
        }
        if (request.capacity() < held) {
            throw new IllegalStateException(
                    "La capacité ne peut pas être inférieure aux " + held + " places déjà réservées.");
        }

        event.update(request.title(), request.summary(), request.description(),
                request.date(), request.venue(), request.city(), request.category(),
                request.price(), request.capacity());
        return AdminEventResponse.from(event, held);
    }

    @Transactional
    public void delete(Long id) {
        Event event = repo.findById(id).orElseThrow(() -> new EventNotFoundException(id));
        Integer held = heldFor(id);
        if (held == null) {
            throw new IllegalStateException("Seat counts unavailable, please retry later.");
        }
        if (held > 0) {
            throw new IllegalStateException("Impossible de supprimer un événement qui a déjà des réservations.");
        }
        repo.delete(event);
    }

    private Integer heldFor(Long id) {
        return seatCounts.held(List.of(id)).get(id);
    }
}