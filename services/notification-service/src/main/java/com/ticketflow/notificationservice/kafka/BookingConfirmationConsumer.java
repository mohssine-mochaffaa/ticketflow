package com.ticketflow.notificationservice.kafka;

import com.ticketflow.notificationservice.dtos.BookingConfirmedEvent;
import com.ticketflow.notificationservice.services.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BookingConfirmationConsumer {

    private final EmailService emailService;

    @KafkaListener(
            topics = "booking-confirmed",
            groupId = "notification-service"
    )
    public void consume(BookingConfirmedEvent event) {

        System.out.println("========== KAFKA MESSAGE RECEIVED ==========");
        System.out.println("Booking ID: " + event.bookingId());
        System.out.println("Client Email: " + event.clientEmail());
        System.out.println("Event Name: " + event.eventName());

        emailService.sendBookingConfirmation(
                event.clientEmail(),
                event.clientId(),
                event.bookingId(),
                event.eventName()
        );
    }
}