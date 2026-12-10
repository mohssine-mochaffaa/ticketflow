package com.ticketflow.paymentservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BookingView(Long id, String customerId, BigDecimal totalPrice,
                          String status, Instant expiresAt) {}