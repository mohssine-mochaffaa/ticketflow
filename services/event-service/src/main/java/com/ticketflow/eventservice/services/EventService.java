package com.ticketflow.eventservice.services;

import com.ticketflow.eventservice.dtos.EventResponse;
import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.entities.EventStatus;
import com.ticketflow.eventservice.exceptions.EventNotFoundException;
import com.ticketflow.eventservice.repos.EventRepo;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EventService {

    private final EventRepo repo;

    public EventService(EventRepo repo) {
        this.repo = repo;
    }

    public Event get(Long id) {
        return repo.findById(id).orElseThrow(() -> new EventNotFoundException(id));
    }

    /**
     * Liste paginée des événements publiés avec filtres via Specification.
     */
    public Page<EventResponse> listPublished(String query, LocalDateTime from, LocalDateTime to, 
                                             String city, String venue, Pageable pageable) {
        
        // Spécification de base : statut PUBLISHED
        Specification<Event> spec = (root, criteria, cb) -> 
            cb.equal(root.get("status"), EventStatus.PUBLISHED);

        // Recherche textuelle dans titre et résumé
        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteria, cb) -> 
                cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("summary")), pattern)
                )
            );
        }

        // Filtre temporel : date de début
        if (from != null) {
            spec = spec.and((root, criteria, cb) -> 
                cb.greaterThanOrEqualTo(root.get("date"), from)
            );
        }

        // Filtre temporel : date de fin
        if (to != null) {
            spec = spec.and((root, criteria, cb) -> 
                cb.lessThanOrEqualTo(root.get("date"), to)
            );
        }

        // Filtre géographique : city
        if (city != null && !city.isBlank()) {
            String pattern = "%" + city.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteria, cb) -> 
                cb.like(cb.lower(root.get("city")), pattern)
            );
        }

        // Filtre géographique : venue
        if (venue != null && !venue.isBlank()) {
            String pattern = "%" + venue.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteria, cb) -> 
                cb.like(cb.lower(root.get("venue")), pattern)
            );
        }

        // Exécuter la requête avec Specification et mapper vers DTO
        return repo.findAll(spec, pageable).map(EventResponse::from);
    }
}
