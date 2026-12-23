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
        int availableSeats,
        String category,
        String city
) {
    public static EventResponse from(Event e) {
        return new EventResponse(e.getId(), e.getName(), e.getVenue(),
                e.getEventTime(), e.getPrice(), e.getTotalSeats(), e.getAvailableSeats(),
                e.getCategory(), e.getCity());
    }
}
