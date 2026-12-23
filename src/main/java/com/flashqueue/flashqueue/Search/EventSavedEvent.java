package com.flashqueue.flashqueue.Search;

import com.flashqueue.flashqueue.Entity.Event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventSavedEvent(Long id, String name, String venue, LocalDateTime eventTime,
                              BigDecimal price, String category, String city) {

    public static EventSavedEvent from(Event e) {
        return new EventSavedEvent(e.getId(), e.getName(), e.getVenue(), e.getEventTime(),
                e.getPrice(), e.getCategory(), e.getCity());
    }
}