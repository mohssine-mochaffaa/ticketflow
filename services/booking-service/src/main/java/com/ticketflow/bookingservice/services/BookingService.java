package com.ticketflow.bookingservice.services;

import com.ticketflow.bookingservice.clients.EventClient;
import com.ticketflow.bookingservice.clients.EventView;
import com.ticketflow.bookingservice.dto.BookingNotificationDetails;
import com.ticketflow.bookingservice.entities.Booking;
import com.ticketflow.bookingservice.entities.BookingStatus;
import com.ticketflow.bookingservice.exceptions.BookingRuleException;
import com.ticketflow.bookingservice.exceptions.ResourceNotFoundException;
import com.ticketflow.bookingservice.exceptions.UpstreamUnavailableException;
import com.ticketflow.bookingservice.repos.BookingRepo;
import com.ticketflow.bookingservice.repos.SeatInventoryRepo;
import feign.FeignException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The remote call (event-service) happens BEFORE the database transaction: a slow service must not
 * keep a database connection busy. The transaction only does the local work.
 */
@Service
public class BookingService {

    private final EventClient events;
    private final BookingRepo bookings;
    private final SeatInventoryRepo inventory;
    private final SeatInventoryInitializer initializer;
    private final TransactionTemplate tx;
    private final Clock clock;

    public BookingService(EventClient events, BookingRepo bookings, SeatInventoryRepo inventory,
                          SeatInventoryInitializer initializer, TransactionTemplate tx, Clock clock) {
        this.events = events;
        this.bookings = bookings;
        this.inventory = inventory;
        this.initializer = initializer;
        this.tx = tx;
        this.clock = clock;
    }

    /**
     * Books {@code quantity} seats of an event for a customer.
     */
    public Booking book(Long eventId, String customerId, int quantity) {
        EventView event = fetchEvent(eventId);

        if (!"PUBLISHED".equals(event.status())) {
            throw new BookingRuleException("The event is not open for booking");
        }
        if (!event.startsAt().isAfter(Instant.now(clock))) {
            throw new BookingRuleException("The event has already started");
        }

        try {
            initializer.ensureExists(eventId, event.capacity());
        } catch (DataAccessException concurrentCreation) {
            // another request created the counter first: that is fine, it exists now
        }
        return tx.execute(status -> {
            if (inventory.reserve(eventId, quantity, event.capacity()) == 0) {
                throw new BookingRuleException("Not enough seats left for this event");
            }
            return bookings.save(new Booking(eventId, event.title(), customerId,
                    quantity, event.price(), Instant.now(clock)));
        });
    }

    /** Cancels one of the customer's bookings and gives its seats back. */
    public Booking cancel(Long id, String customerId) {
        return tx.execute(status -> {
            Booking booking = getOwned(id, customerId);
            booking.cancel();
            inventory.release(booking.getEventId(), booking.getQuantity());
            return bookings.save(booking);
        });
    }

    /** Returns the booking only if it belongs to the customer; 404 otherwise, so ids are not revealed. */
    public Booking getOwned(Long id, String customerId) {
        Booking booking = bookings.findById(id)
                .filter(b -> b.getCustomerId().equals(customerId))
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + id + " not found"));
        return booking;
    }

    /** The customer's bookings, newest first. */
    public List<Booking> list(String customerId) {
        return bookings.findByCustomerIdOrderByCreatedAtDescIdDesc(customerId);
    }

    private EventView fetchEvent(Long eventId) {
        try {
            return events.get(eventId);
        } catch (FeignException e) {
            if (e.status() == 404) {
                throw new ResourceNotFoundException("Event " + eventId + " not found");
            }else{
                System.out.println(e.getMessage());
            }
            throw new UpstreamUnavailableException("event service", e);
        }
    }


    public BookingNotificationDetails getNotificationDetails(
            Long id,
            String clientEmail
    ) {
        Booking booking = bookings.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Booking not found")
                );

        return new BookingNotificationDetails(
                booking.getId(),
                booking.getCustomerId(),
                clientEmail,
                booking.getEventId(),
                booking.getEventTitle()
        );
    }

    public Booking confirm(Long id) {
        return tx.execute(s -> {
            Booking b = bookings.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Booking " + id + " not found"));
            if (b.getStatus() == BookingStatus.CONFIRMED) {
                return b;                                   // idempotent: a retry is harmless
            }
            if (b.getExpiresAt().isBefore(Instant.now(clock))) {
                throw new BookingRuleException("The reservation has expired");
            }
            b.confirm();                                    // throws if CANCELLED
            return bookings.save(b);
        });
    }

    /** For payment-service: no ownership check, internal use only. */
    public Booking getInternal(Long id) {
        return bookings.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + id + " not found"));
    }


    @Scheduled(fixedDelay = 60_000)
    public void expirePending() {
        List<Long> ids = bookings.findByStatusAndExpiresAtBefore(BookingStatus.PENDING, Instant.now(clock))
                .stream().map(Booking::getId).toList();
        for (Long id : ids) {
            tx.executeWithoutResult(status -> bookings.findById(id)
                    .filter(b -> b.getStatus() == BookingStatus.PENDING) // may have been paid meanwhile
                    .ifPresent(b -> {
                        b.cancel();
                        inventory.release(b.getEventId(), b.getQuantity());
                        bookings.save(b);
                    }));
        }
    }
}