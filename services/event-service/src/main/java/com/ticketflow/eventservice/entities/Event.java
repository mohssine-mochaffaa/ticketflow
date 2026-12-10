package com.ticketflow.eventservice.entities;

import com.ticketflow.eventservice.exceptions.InvalidEventStateException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "event_date", nullable = false)
    private LocalDateTime date;

    @Column(nullable = false, length = 180)
    private String venue;

    @Column(nullable = false, length = 120)
    private String city;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "booked_seats", nullable = false)
    private int bookedSeats;

    protected Event() {}

    // Event.java
    public void update(String title, String summary, String description,
                       LocalDateTime date, String venue, String city,
                       String category, BigDecimal price, int capacity) {
        if (capacity < this.bookedSeats) {
            throw new IllegalStateException(
                    "La capacité ne peut pas être inférieure au nombre de places déjà réservées (" + bookedSeats + ").");
        }
        this.title = title;
        this.summary = summary;
        this.description = description;
        this.date = date;
        this.venue = venue;
        this.city = city;
        this.category = category;
        this.price = price;
        this.capacity = capacity;
    }

    public boolean hasBookings() {
        return bookedSeats > 0;
    }

    public static Event draft(String title, String summary, String description,
                              LocalDateTime date, String venue, String city,
                              String category, BigDecimal price, int capacity) {
        Event event = new Event();
        event.title = title.trim();
        event.summary = summary.trim();
        event.description = description.trim();
        event.date = date;
        event.venue = venue.trim();
        event.city = city.trim();
        event.category = category.trim();
        event.price = price;
        event.capacity = capacity;
        event.bookedSeats = 0;
        event.status = EventStatus.DRAFT;
        return event;
    }

    public void publish(LocalDateTime now) {
        if (status != EventStatus.DRAFT) {
            throw new InvalidEventStateException("Seul un brouillon peut être publié.");
        }
        if (!date.isAfter(now)) {
            throw new InvalidEventStateException("La date de l’événement doit être future pour le publier.");
        }
        status = EventStatus.PUBLISHED;
    }

    public Long getId() { return id; }

    public String getTitle() { return title; }

    public String getSummary() { return summary; }

    public String getDescription() { return description; }

    public LocalDateTime getDate() { return date; }

    public String getVenue() { return venue; }

    public String getCity() { return city; }

    public String getCategory() { return category; }

    public BigDecimal getPrice() { return price; }

    public EventStatus getStatus() { return status; }

    public int getCapacity() { return capacity; }

    public int getBookedSeats() { return bookedSeats; }
}
