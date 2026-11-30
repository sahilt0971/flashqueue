package com.flashqueue.flashqueue.Service;

import com.flashqueue.flashqueue.Dto.BookingRequest;
import com.flashqueue.flashqueue.Dto.BookingResponse;
import com.flashqueue.flashqueue.Entity.*;
import com.flashqueue.flashqueue.Exception.ResourceNotFoundException;
import com.flashqueue.flashqueue.Exception.SeatNotAvailableException;
import com.flashqueue.flashqueue.repository.BookingRepository;
import com.flashqueue.flashqueue.repository.EventRepository;      // NEW import
import com.flashqueue.flashqueue.repository.SeatRepository;
import com.flashqueue.flashqueue.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;      // NEW field, goes with the other fields

    // ---------- FIX 1 (your existing method, leave it unchanged) ----------
    @Transactional
    public BookingResponse book(String email, BookingRequest req) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));

        Seat seat = seatRepository.findById(req.seatId())
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + req.seatId()));

        if (seat.getStatus() != SeatStatus.AVAILABLE) {
            throw new SeatNotAvailableException("Seat " + seat.getSeatNumber() + " is already taken");
        }

        seat.setStatus(SeatStatus.BOOKED);
        Event event = seat.getEvent();
        event.setAvailableSeats(event.getAvailableSeats() - 1);

        Booking booking = bookingRepository.save(
                Booking.builder().user(user).seat(seat).build());

        return BookingResponse.from(booking);
    }

    // ---------- NEW: everything from your excerpt goes below ----------

    // FIX 2: pessimistic. Other threads block on this row until we commit.
    @Transactional
    public BookingResponse bookPessimistic(String email, BookingRequest req) {
        User user = findUser(email);
        Seat seat = seatRepository.findByIdForUpdate(req.seatId())
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + req.seatId()));
        return reserve(user, seat);
    }

    // FIX 3: optimistic. Plain read; the @Version check happens at commit.
    @Transactional
    public BookingResponse bookOptimistic(String email, BookingRequest req) {
        User user = findUser(email);
        Seat seat = seatRepository.findById(req.seatId())
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + req.seatId()));
        return reserve(user, seat);
    }

    private BookingResponse reserve(User user, Seat seat) {
        if (seat.getStatus() != SeatStatus.AVAILABLE) {
            throw new SeatNotAvailableException("Seat " + seat.getSeatNumber() + " is already taken");
        }
        seat.setStatus(SeatStatus.BOOKED);

        // atomic counter update, done by the database
        if (eventRepository.decrementAvailableSeats(seat.getEvent().getId()) == 0) {
            throw new SeatNotAvailableException("Event is sold out");
        }

        Booking booking = bookingRepository.save(
                Booking.builder().user(user).seat(seat).build());
        return BookingResponse.from(booking);
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}