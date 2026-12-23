package com.ticketflow.customerservice.dto;

public record RegisterResponse(
        String message,
        String username,
        String email
) {
}