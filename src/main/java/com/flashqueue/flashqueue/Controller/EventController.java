package com.flashqueue.flashqueue.Controller;

import com.flashqueue.flashqueue.Dto.CreateEventRequest;
import com.flashqueue.flashqueue.Dto.EventResponse;
import com.flashqueue.flashqueue.Dto.SeatResponse;
import com.flashqueue.flashqueue.Dto.UpdateEventRequest;
import com.flashqueue.flashqueue.Search.EventSearchService;
import com.flashqueue.flashqueue.Service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final EventSearchService searchService;

    @GetMapping("/search")
    public List<EventResponse> search(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) BigDecimal maxPrice) {
        if (q == null || q.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "q is required");
        }
        return searchService.search(q, maxPrice);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)          // 201 instead of 200
    public EventResponse create(@Valid @RequestBody CreateEventRequest request) {
        return eventService.createEvent(request);
    }

    @PutMapping("/{id}")
    public EventResponse update(@PathVariable Long id,
                                @Valid @RequestBody UpdateEventRequest request,
                                Authentication auth) {
        // Checked here because SecurityConfig has no admin rule for PUT
        if (auth.getAuthorities().stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
        return eventService.updateEvent(id, request);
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

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleStatus(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("error", String.valueOf(ex.getReason())));
    }
}