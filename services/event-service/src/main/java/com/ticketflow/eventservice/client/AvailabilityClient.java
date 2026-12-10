package com.ticketflow.eventservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@FeignClient(name = "booking-service", url = "${ticketflow.clients.booking-service.url:}")
public interface AvailabilityClient {
    @GetMapping("/api/bookings/availability")
    Map<Long, Integer> booked(@RequestParam("eventIds") List<Long> eventIds);
}