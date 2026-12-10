package com.ticketflow.eventservice.controllers;

import com.ticketflow.eventservice.dtos.EventBookingView;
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
import org.springframework.data.web.PageableDefault;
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
        return service.getPublicResponse(id);
    }


    @GetMapping
    public Page<EventResponse> listPublished(
            @RequestParam(required = false) String q,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String venue,
            @PageableDefault(
                    page = 0,
                    size = 20,
                    sort = "date",
                    direction = Sort.Direction.ASC
            ) Pageable pageable) {

        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("Maximum page size is 100");
        }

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

    @GetMapping("/{id}/booking-info")
    EventBookingView bookingInfo(@PathVariable Long id) {
        return service.bookingInfo(id);
    }
}