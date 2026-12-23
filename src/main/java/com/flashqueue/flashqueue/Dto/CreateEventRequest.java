package com.flashqueue.flashqueue.Dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateEventRequest(
        @NotBlank(message = "name is required")
        String name,

        @NotBlank(message = "venue is required")
        String venue,

        @NotNull(message = "eventTime is required")
        @Future(message = "eventTime must be in the future")
        LocalDateTime eventTime,

        @NotNull
        @DecimalMin(value = "0.0", inclusive = false, message = "price must be positive")
        BigDecimal price,

        @Min(value = 1, message = "must have at least 1 seat")
        @Max(value = 10000, message = "max 10000 seats")
        int totalSeats,

        String category,

        String city
) {
        public CreateEventRequest(String name, String venue, LocalDateTime eventTime,
                                  BigDecimal price, int totalSeats) {
                this(name, venue, eventTime, price, totalSeats, null, null);
        }
}
