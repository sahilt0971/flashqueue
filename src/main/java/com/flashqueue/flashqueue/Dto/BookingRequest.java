package com.flashqueue.flashqueue.Dto;

import jakarta.validation.constraints.NotNull;

public record BookingRequest(
        @NotNull(message = "seatId is required") Long seatId
) {}