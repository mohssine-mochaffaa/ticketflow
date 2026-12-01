package com.ticketflow.bookingservice.repos;

import com.ticketflow.bookingservice.entities.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepo extends JpaRepository<Booking, Long> {

    List<Booking> findByCustomerIdOrderByCreatedAtDescIdDesc(Long customerId);

    List<Booking> findAllByOrderByCreatedAtDescIdDesc();
}