package com.flashqueue.flashqueue.Controller;

import com.flashqueue.flashqueue.Dto.BookingRequest;
import com.flashqueue.flashqueue.Dto.BookingResponse;
import com.flashqueue.flashqueue.repository.BookingRepository;
import com.flashqueue.flashqueue.Service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final BookingRepository bookingRepository;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@AuthenticationPrincipal UserDetails user,
                                @Valid @RequestBody BookingRequest request) {
        return bookingService.bookPessimistic(user.getUsername(), request);
    }

    @GetMapping("/mine")
    @Transactional(readOnly = true)
    public List<BookingResponse> mine(@AuthenticationPrincipal UserDetails user) {
        return bookingRepository.findByUserEmail(user.getUsername())
                .stream().map(BookingResponse::from).toList();
    }
}