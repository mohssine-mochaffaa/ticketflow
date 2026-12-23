package com.ticketflow.eventservice.services;

import com.ticketflow.eventservice.client.AvailabilityClient;
import com.ticketflow.eventservice.dtos.EventBookingView;
import com.ticketflow.eventservice.dtos.EventResponse;
import com.ticketflow.eventservice.entities.Event;
import com.ticketflow.eventservice.entities.EventStatus;
import com.ticketflow.eventservice.exceptions.EventNotFoundException;
import com.ticketflow.eventservice.repos.EventRepo;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class EventService {

    private static final Logger log = LoggerFactory.getLogger(EventService.class);
    private static final Set<String> PUBLIC_SORT = Set.of("date", "title", "price", "city", "venue");

    private final EventRepo repo;
    private final AvailabilityClient availability;
    private final ZoneId zone;

    public EventService(EventRepo repo,
                        AvailabilityClient availability,
                        @Value("${ticketflow.timezone:Africa/Casablanca}") ZoneId zone) {
        this.repo = repo;
        this.availability = availability;
        this.zone = zone;
    }

    /** Public read: drafts are hidden. */
    public Event getPublic(Long id) {
        return repo.findById(id)
                .filter(e -> e.getStatus() != EventStatus.DRAFT)
                .orElseThrow(() -> new EventNotFoundException(id));
    }

    /** Detail response with the live seat count from booking-service. */
    public EventResponse getPublicResponse(Long id) {
        Event event = getPublic(id);
        return EventResponse.from(event, bookedCounts(List.of(event.getId())).get(event.getId()));
    }

    public Page<EventResponse> listPublished(String query, LocalDateTime from, LocalDateTime to,
                                             String city, String venue, Pageable pageable) {
        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("Maximum page size is 100");
        }
        if (pageable.getSort().stream().anyMatch(o -> !PUBLIC_SORT.contains(o.getProperty()))) {
            throw new IllegalArgumentException("Unsupported sort field");
        }

        Specification<Event> spec = (root, criteria, cb) ->
                cb.equal(root.get("status"), EventStatus.PUBLISHED);

        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteria, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("summary")), pattern)));
        }
        if (from != null) {
            spec = spec.and((root, criteria, cb) -> cb.greaterThanOrEqualTo(root.get("date"), from));
        }
        if (to != null) {
            spec = spec.and((root, criteria, cb) -> cb.lessThanOrEqualTo(root.get("date"), to));
        }
        if (city != null && !city.isBlank()) {
            String pattern = "%" + city.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteria, cb) -> cb.like(cb.lower(root.get("city")), pattern));
        }
        if (venue != null && !venue.isBlank()) {
            String pattern = "%" + venue.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, criteria, cb) -> cb.like(cb.lower(root.get("venue")), pattern));
        }

        Page<Event> page = repo.findAll(spec, pageable);
        Map<Long, Integer> held = bookedCounts(page.getContent().stream().map(Event::getId).toList());
        return page.map(e -> EventResponse.from(e, held.get(e.getId())));
    }

    public EventBookingView bookingInfo(Long id) {
        return EventBookingView.from(getPublic(id), zone);
    }

    private Map<Long, Integer> bookedCounts(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            return availability.booked(ids);
        }catch (Exception e) {
            log.error(
                    "Failed to retrieve booked seats from booking-service. Event IDs: {}",
                    ids,
                    e
            );
            return Map.of();
        }
    }
}