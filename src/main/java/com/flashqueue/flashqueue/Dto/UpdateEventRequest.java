package com.flashqueue.flashqueue.Dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UpdateEventRequest(
        @NotBlank String name,
        @NotBlank String venue,
        @NotNull @Future LocalDateTime eventTime,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal price,
        String category,
        String city
) {}