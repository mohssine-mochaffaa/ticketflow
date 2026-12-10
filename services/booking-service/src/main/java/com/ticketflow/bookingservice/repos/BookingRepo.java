package com.ticketflow.bookingservice.repos;

import com.ticketflow.bookingservice.entities.Booking;
import com.ticketflow.bookingservice.entities.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface BookingRepo extends JpaRepository<Booking, Long> {

    List<Booking> findByCustomerIdOrderByCreatedAtDescIdDesc(String customerId);
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, Instant now);
    List<Booking> findAllByOrderByCreatedAtDescIdDesc();
}