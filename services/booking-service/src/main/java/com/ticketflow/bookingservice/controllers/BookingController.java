package com.ticketflow.bookingservice.controllers;

import com.ticketflow.bookingservice.dto.BookingNotificationDetails;
import com.ticketflow.bookingservice.dto.BookingRequest;
import com.ticketflow.bookingservice.dto.BookingResponse;
import com.ticketflow.bookingservice.repos.SeatInventoryRepo;
import com.ticketflow.bookingservice.services.BookingService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService service;
    private final SeatInventoryRepo inventory;

    public BookingController(BookingService service,SeatInventoryRepo inventory) {

        this.service = service;
        this.inventory = inventory;
    }


    @GetMapping("/{id}/notification-details")
    public BookingNotificationDetails getNotificationDetails(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        String clientEmail = jwt.getClaimAsString("email");

        return service.getNotificationDetails(id, clientEmail);
    }

    @PostMapping
    ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request,
                                           @AuthenticationPrincipal Jwt jwt) {
        BookingResponse created = BookingResponse.from(
                service.book(request.eventId(), jwt.getSubject(), request.quantity()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    List<BookingResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(jwt.getSubject()).stream().map(BookingResponse::from).toList();
    }

    @GetMapping("/{id}")
    BookingResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return BookingResponse.from(service.getOwned(id, jwt.getSubject()));
    }

    @PostMapping("/{id}/cancel")
    BookingResponse cancel(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return BookingResponse.from(service.cancel(id, jwt.getSubject()));
    }

    @GetMapping("/availability")
    Map<Long, Integer> booked(@RequestParam List<Long> eventIds) {
        if (eventIds.size() > 100) {
            throw new IllegalArgumentException("Maximum 100 events per call");
        }
        Map<Long, Integer> result = new HashMap<>();
        eventIds.forEach(id -> result.put(id, 0));   // no counter row yet = nothing booked
        inventory.findByEventIdIn(eventIds)
                .forEach(s -> result.put(s.getEventId(), s.getHeld()));
        return result;
    }

    @GetMapping("/{id}/internal")
    BookingResponse getInternal(@PathVariable Long id) {
        return BookingResponse.from(service.getInternal(id));
    }

    @PostMapping("/{id}/confirm")
    BookingResponse confirm(@PathVariable Long id) {
        return BookingResponse.from(service.confirm(id));
    }
}