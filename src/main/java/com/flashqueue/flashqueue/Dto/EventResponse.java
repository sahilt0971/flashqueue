package com.flashqueue.flashqueue.Dto;
import com.flashqueue.flashqueue.Entity.Event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String name,
        String venue,
        LocalDateTime eventTime,
        BigDecimal price,
        int totalSeats,
        int availableSeats
) {
    // static factory: converts an entity into a response
    public static EventResponse from(Event e) {
        return new EventResponse(e.getId(), e.getName(), e.getVenue(),
                e.getEventTime(), e.getPrice(), e.getTotalSeats(), e.getAvailableSeats());
    }
}
