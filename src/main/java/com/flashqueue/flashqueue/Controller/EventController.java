package com.flashqueue.flashqueue.Controller;


import com.flashqueue.flashqueue.Dto.CreateEventRequest;
import com.flashqueue.flashqueue.Dto.EventResponse;
import com.flashqueue.flashqueue.Dto.SeatResponse;
import com.flashqueue.flashqueue.Service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)          // 201 instead of 200
    public EventResponse create(@Valid @RequestBody CreateEventRequest request) {
        return eventService.createEvent(request);
    }

    @GetMapping
    public List<EventResponse> list() {
        return eventService.getAllEvents();
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id) {
        return eventService.getEvent(id);
    }

    @GetMapping("/{id}/seats")
    public List<SeatResponse> seats(@PathVariable Long id) {
        return eventService.getSeats(id);
    }
}
