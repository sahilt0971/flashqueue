package com.flashqueue.flashqueue.Service;

import com.flashqueue.flashqueue.Search.EventSavedEvent;
import org.springframework.context.ApplicationEventPublisher;
import com.flashqueue.flashqueue.Dto.CreateEventRequest;
import com.flashqueue.flashqueue.Dto.EventResponse;
import com.flashqueue.flashqueue.Dto.SeatResponse;
import com.flashqueue.flashqueue.Entity.Event;
import com.flashqueue.flashqueue.Entity.Seat;
import com.flashqueue.flashqueue.Entity.SeatStatus;
import com.flashqueue.flashqueue.Exception.ResourceNotFoundException;
import com.flashqueue.flashqueue.repository.EventRepository;
import com.flashqueue.flashqueue.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.flashqueue.flashqueue.Dto.UpdateEventRequest;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor     // Lombok generates a constructor for all final fields
public class EventService {

    // Dependency Injection: Spring supplies these via the generated constructor
    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;
    private final ApplicationEventPublisher publisher;

    @Transactional      // everything inside succeeds together or rolls back together
    public EventResponse createEvent(CreateEventRequest req) {
        Event event = Event.builder()
                .name(req.name())
                .venue(req.venue())
                .eventTime(req.eventTime())
                .price(req.price())
                .category(req.category())
                .city(req.city())
                .totalSeats(req.totalSeats())
                .availableSeats(req.totalSeats())
                .build();
        event = eventRepository.save(event);

        // generate seats: S1, S2, ... Sn
        List<Seat> seats = new ArrayList<>();
        for (int i = 1; i <= req.totalSeats(); i++) {
            seats.add(Seat.builder()
                    .event(event)
                    .seatNumber("S" + i)
                    .status(SeatStatus.AVAILABLE)
                    .build());
        }
        seatRepository.saveAll(seats);
        publisher.publishEvent(EventSavedEvent.from(event));

        return EventResponse.from(event);
    }

    @Transactional
    public EventResponse updateEvent(Long id, UpdateEventRequest req) {
        if (eventRepository.updateDetails(id, req.name(), req.venue(), req.eventTime(),
                req.price(), req.category(), req.city()) == 0) {
            throw new ResourceNotFoundException("Event not found: " + id);
        }
        Event event = findEventOrThrow(id);
        publisher.publishEvent(EventSavedEvent.from(event));
        return EventResponse.from(event);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAllEvents() {
        return eventRepository.findAll().stream().map(EventResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public EventResponse getEvent(Long id) {
        return EventResponse.from(findEventOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<SeatResponse> getSeats(Long eventId) {
        findEventOrThrow(eventId);      // 404 if the event doesn't exist
        return seatRepository.findByEventId(eventId).stream()
                .map(SeatResponse::from).toList();
    }

    private Event findEventOrThrow(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + id));
    }
}