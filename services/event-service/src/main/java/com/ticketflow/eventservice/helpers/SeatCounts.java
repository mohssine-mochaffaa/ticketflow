package com.ticketflow.eventservice.helpers;

import com.ticketflow.eventservice.client.AvailabilityClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Component
public class SeatCounts {

    private static final Logger log = LoggerFactory.getLogger(SeatCounts.class);
    private final AvailabilityClient client;

    public SeatCounts(AvailabilityClient client) {
        this.client = client;
    }

    /** eventId -> held seats. Empty map if booking-service is unreachable. */
    public Map<Long, Integer> held(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        try {
            return client.booked(List.copyOf(ids));
        } catch (Exception e) {
            log.warn("booking-service unavailable, seat counts unknown", e);
            return Map.of();
        }
    }
}