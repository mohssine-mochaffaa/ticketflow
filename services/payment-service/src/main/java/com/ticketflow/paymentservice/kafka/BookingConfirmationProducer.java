
package com.ticketflow.paymentservice.kafka;

import com.ticketflow.paymentservice.dtos.BookingConfirmedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class BookingConfirmationProducer {

    private static final String TOPIC = "booking-confirmed";

    private final KafkaTemplate<String, BookingConfirmedEvent> kafkaTemplate;

    public CompletableFuture<SendResult<String, BookingConfirmedEvent>> publish(
            BookingConfirmedEvent event
    ) {
        return kafkaTemplate.send(
                TOPIC,
                event.bookingId().toString(),
                event
        ).whenComplete((result, exception) -> {
            if (exception != null) {
                System.err.println("Kafka publishing failed: " + exception.getMessage());
            } else {
                System.out.println("Kafka message sent successfully!");
                System.out.println("Topic: " + result.getRecordMetadata().topic());
                System.out.println("Partition: " + result.getRecordMetadata().partition());
                System.out.println("Offset: " + result.getRecordMetadata().offset());
            }
        });
    }
}
