package com.ticketflow.eventservice.controllers;

import com.ticketflow.eventservice.dtos.AdminEventResponse;
import com.ticketflow.eventservice.services.AdminEventService;
import com.ticketflow.eventservice.dtos.EventRequest;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/events")
public class AdminEventController {
    private final AdminEventService service;

    public AdminEventController(AdminEventService service) {
        this.service = service;
    }

    @GetMapping
    public Page<AdminEventResponse> list(@PageableDefault(size = 20, sort = "date") Pageable pageable) {
        return service.list(pageable);
    }

    @PostMapping
    public ResponseEntity<AdminEventResponse> create(@Valid @RequestBody EventRequest request) {
        AdminEventResponse event = service.create(request);
        // A relative URI also preserves the /event-service prefix when called through the gateway.
        var location = URI.create("../events/" + event.id());
        return ResponseEntity.created(location).body(event);
    }

    @PostMapping("/{id}/publish")
    public AdminEventResponse publish(@PathVariable Long id) {
        return service.publish(id);
    }

    @PutMapping("/{id}")
    public AdminEventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
