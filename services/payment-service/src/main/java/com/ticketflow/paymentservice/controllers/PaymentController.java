package com.ticketflow.paymentservice.controllers;


import com.ticketflow.paymentservice.client.BookingClient;
import com.ticketflow.paymentservice.client.BookingView;
import com.ticketflow.paymentservice.dtos.PaymentRequest;
import com.ticketflow.paymentservice.dtos.PaymentResponse;
import com.ticketflow.paymentservice.entities.PaymentStatus;
import com.ticketflow.paymentservice.exceptions.PaymentRuleException;
import com.ticketflow.paymentservice.exceptions.ProviderUnavailableException;
import com.ticketflow.paymentservice.exceptions.ResourceNotFoundException;
import com.ticketflow.paymentservice.service.PaymentService;
import com.ticketflow.paymentservice.service.PaymentService.Outcome;
import feign.FeignException;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService service;
    private final BookingClient bookingClient;

    public PaymentController(PaymentService service,BookingClient bookingClient) {

        this.service = service;
        this.bookingClient = bookingClient;
    }

    /**
     * 201 + Location when this request created the payment; 200 when the booking already had one (the same
     * request sent again, or a retry after a failure). A refused card is a normal result: the status in the
     * body is FAILED, not an HTTP error.
     */
    @PostMapping
    ResponseEntity<PaymentResponse> charge(@Valid @RequestBody PaymentRequest request,
                                           @AuthenticationPrincipal Jwt jwt) {
        BookingView booking = fetchBooking(request.bookingId());

        if (!booking.customerId().equals(jwt.getSubject())) {
            throw new ResourceNotFoundException("Booking " + request.bookingId() + " not found");
        }
        boolean alreadyPaid = service.findByBooking(booking.id())
                .map(p -> p.getStatus() == PaymentStatus.SUCCEEDED).orElse(false);
        if (!alreadyPaid && (!"PENDING".equals(booking.status()) || !booking.expiresAt().isAfter(Instant.now()))) {
            throw new PaymentRuleException("This booking can no longer be paid");
        }

        Outcome outcome = service.charge(booking.id(), booking.totalPrice(), request.cardToken());
        PaymentResponse body = PaymentResponse.from(outcome.payment());
        if (!outcome.created()) {
            return ResponseEntity.ok(body);
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(body.id()).toUri();
        return ResponseEntity.created(location).body(body);
    }

    private BookingView fetchBooking(Long id) {
        try {
            return bookingClient.get(id);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Booking " + id + " not found");
        } catch (FeignException e) {
            System.out.println(e.getMessage());
            throw new ProviderUnavailableException("The booking service is unavailable");
        }
    }

    /** All payments, newest first. Optional {@code ?bookingId=} filter. */
    @GetMapping
    List<PaymentResponse> list(@RequestParam(required = false) Long bookingId) {
        return service.list(bookingId).stream().map(PaymentResponse::from).toList();
    }

    @GetMapping("/{id}")
    PaymentResponse get(@PathVariable Long id) {
        return PaymentResponse.from(service.get(id));
    }

    @PostMapping("/{id}/refund")
    PaymentResponse refund(@PathVariable Long id) {
        return PaymentResponse.from(service.refund(id));
    }
}