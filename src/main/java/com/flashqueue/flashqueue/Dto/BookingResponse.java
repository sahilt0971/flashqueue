package com.flashqueue.flashqueue.Dto;

import com.flashqueue.flashqueue.Entity.Booking;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
        Long bookingId,
        Long eventId,
        String eventName,
        String seatNumber,
        BigDecimal price,
        Instant bookedAt
) {
    public static BookingResponse from(Booking b) {
        var seat = b.getSeat();
        var event = seat.getEvent();
        return new BookingResponse(b.getId(), event.getId(), event.getName(),
                seat.getSeatNumber(), event.getPrice(), b.getCreatedAt());
    }
}