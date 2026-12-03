package com.ticketflow.eventservice.dtos;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank @Size(max = 180) String title,
        @NotBlank @Size(max = 500) String summary,
        @NotBlank @Size(max = 5000) String description,
        @NotNull @Future LocalDateTime date,
        @NotBlank @Size(max = 180) String venue,
        @NotBlank @Size(max = 120) String city,
        @NotBlank @Size(max = 100) String category,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal price,
        @Positive int capacity) {
}