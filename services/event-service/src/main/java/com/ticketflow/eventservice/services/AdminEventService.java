package com.ticketflow.eventservice.admin;

import com.ticketflow.eventservice.dtos.AdminEventResponse;
import com.ticketflow.eventservice.dtos.EventRequest;
import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.exceptions.EventNotFoundException;
import com.ticketflow.eventservice.repos.EventRepo;
import java.time.LocalDateTime;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminEventService {
    private static final Set<String> SORT_FIELDS = Set.of(
            "id", "title", "date", "venue", "city", "category", "price", "status", "capacity", "bookedSeats");
    private final EventRepo repo;

    public AdminEventService(EventRepo repo) {
        this.repo = repo;
    }

    public Page<AdminEventResponse> list(Pageable pageable) {
        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("La taille maximale d’une page est de 100 événements.");
        }
        if (pageable.getSort().stream().anyMatch(order -> !SORT_FIELDS.contains(order.getProperty()))) {
            throw new IllegalArgumentException("Le champ de tri demandé n’est pas pris en charge.");
        }
        return repo.findAll(pageable).map(AdminEventResponse::from);
    }

    @Transactional
    public AdminEventResponse create(EventRequest request) {
        Event event = Event.draft(request.title(), request.summary(), request.description(),
                request.date(), request.venue(), request.city(), request.category(),
                request.price(), request.capacity());
        return AdminEventResponse.from(repo.save(event));
    }

    @Transactional
    public AdminEventResponse publish(Long id) {
        Event event = repo.findById(id).orElseThrow(() -> new EventNotFoundException(id));
        event.publish(LocalDateTime.now());
        return AdminEventResponse.from(event);
    }
}
