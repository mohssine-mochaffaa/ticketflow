package com.ticketflow.paymentservice.client;

import com.ticketflow.paymentservice.config.BookingFeignConfig;
import com.ticketflow.paymentservice.dtos.BookingNotificationDetails;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "booking-service",configuration = BookingFeignConfig.class)
public interface BookingClient {

    @GetMapping("/api/bookings/{id}/internal")
    BookingView get(@PathVariable("id") Long id);

    @PostMapping("/api/bookings/{id}/confirm")
    void confirm(@PathVariable("id") Long id);

    @GetMapping("/api/bookings/{id}/notification-details")
    BookingNotificationDetails getNotificationDetails(
            @PathVariable("id") Long bookingId
    );
}