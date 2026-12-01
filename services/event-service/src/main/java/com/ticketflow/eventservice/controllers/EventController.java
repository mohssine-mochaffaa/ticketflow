package com.ticketflow.eventservice.controllers;

import com.ticketflow.eventservice.dtos.EventRequest;
import com.ticketflow.eventservice.dtos.EventResponse;
import com.ticketflow.eventservice.services.EventService;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.Arrays;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request) {
        // Note: Create logic needs to be implemented in Service
        throw new UnsupportedOperationException("Create endpoint not yet implemented");
    }

    @GetMapping("/{id}")
    EventResponse get(@PathVariable Long id) {
        return EventResponse.from(service.get(id));
    }

    /**
     * Catalogue public paginé avec filtres avancés.
     * Retourne uniquement les événements PUBLISHED.
     * 
     * @param q recherche textuelle (titre, résumé)
     * @param from début de période (format ISO-8601)
     * @param to fin de période (format ISO-8601)
     * @param city filtre par ville (recherche dans venue)
     * @param venue filtre par lieu exact
     * @param page numéro de page (défaut: 0)
     * @param size taille de page (défaut: 20, max: 100)
     * @param sort champs de tri (format: "field,direction")
     * @return page d'événements publiés
     */
    @GetMapping
    public Page<EventResponse> listPublished(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String venue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startsAt,asc") String[] sort) {

        // Validation
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be non-negative and size between 1 and 100");
        }

        // Construction du Sort
        Sort ordering = Sort.by(Arrays.stream(sort).map(value -> {
            String[] parts = value.split(",", 2);
            Sort.Direction direction = parts.length > 1 && parts[1].equalsIgnoreCase("desc") 
                    ? Sort.Direction.DESC 
                    : Sort.Direction.ASC;
            return new Sort.Order(direction, parts[0]);
        }).toList());

        Pageable pageable = PageRequest.of(page, size, ordering);

        // Appel du service avec Specification (supporte LocalDateTime directement)
        return service.listPublished(q, from, to, city, venue, pageable);
    }

    @PutMapping("/{id}")
    EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        // Note: Update logic needs to be implemented in Service
        throw new UnsupportedOperationException("Update endpoint not yet implemented");
    }

    @PostMapping("/{id}/publish")
    EventResponse publish(@PathVariable Long id) {
        // Note: Publish logic needs to be implemented in Service
        throw new UnsupportedOperationException("Publish endpoint not yet implemented");
    }

    @PostMapping("/{id}/cancel")
    EventResponse cancel(@PathVariable Long id) {
        // Note: Cancel logic needs to be implemented in Service
        throw new UnsupportedOperationException("Cancel endpoint not yet implemented");
    }

    @PostMapping("/{id}/close")
    EventResponse close(@PathVariable Long id) {
        // Note: Close logic needs to be implemented in Service
        throw new UnsupportedOperationException("Close endpoint not yet implemented");
    }
}