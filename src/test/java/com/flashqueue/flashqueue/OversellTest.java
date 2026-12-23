package com.flashqueue.flashqueue;

import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.flashqueue.flashqueue.Dto.BookingRequest;
import com.flashqueue.flashqueue.Dto.CreateEventRequest;
import com.flashqueue.flashqueue.Dto.EventResponse;
import com.flashqueue.flashqueue.Entity.Role;
import com.flashqueue.flashqueue.Entity.Seat;
import com.flashqueue.flashqueue.Entity.User;
import com.flashqueue.flashqueue.Exception.SeatNotAvailableException;
import com.flashqueue.flashqueue.repository.BookingRepository;
import com.flashqueue.flashqueue.repository.EventRepository;
import com.flashqueue.flashqueue.repository.SeatRepository;
import com.flashqueue.flashqueue.repository.UserRepository;
import com.flashqueue.flashqueue.Service.BookingService;
import com.flashqueue.flashqueue.Service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class OversellTest {

    @MockitoBean VectorStore vectorStore;
    @Autowired BookingService bookingService;
    @Autowired EventService eventService;
    @Autowired UserRepository userRepository;
    @Autowired SeatRepository seatRepository;
    @Autowired EventRepository eventRepository;
    @Autowired BookingRepository bookingRepository;

    interface BookingAction {
        void run(String email, BookingRequest req) throws Exception;
    }

    @Test
    void constraintOnly() throws Exception {
        fight("1. UNIQUE CONSTRAINT", bookingService::book);
    }

    @Test
    void pessimistic() throws Exception {
        fight("2. PESSIMISTIC LOCK", bookingService::bookPessimistic);
    }

    @Test
    void optimistic() throws Exception {
        fight("3. OPTIMISTIC LOCK", bookingService::bookOptimistic);
    }

    private void fight(String label, BookingAction action) throws Exception {
        String email = "race-" + UUID.randomUUID() + "@test.com";
        userRepository.save(User.builder().fullName("Race Tester").email(email)
                .passwordHash("not-used").role(Role.USER).build());

        EventResponse event = eventService.createEvent(new CreateEventRequest(
                "Race Test Event", "Test Arena",
                LocalDateTime.now().plusDays(10), new BigDecimal("100.00"), 1));
        Seat seat = seatRepository.findByEventId(event.id()).get(0);

        int threads = 50;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger won = new AtomicInteger();
        AtomicInteger taken = new AtomicInteger();      // saw BOOKED, rejected politely
        AtomicInteger conflict = new AtomicInteger();   // lost the race at the DB level
        AtomicInteger other = new AtomicInteger();      // unexpected errors

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    action.run(email, new BookingRequest(seat.getId()));
                    won.incrementAndGet();
                } catch (SeatNotAvailableException e) {
                    taken.incrementAndGet();
                } catch (DataIntegrityViolationException | OptimisticLockingFailureException e) {
                    conflict.incrementAndGet();
                } catch (Exception e) {
                    other.incrementAndGet();
                    e.printStackTrace();
                }
            });
        }

        ready.await();
        long t0 = System.nanoTime();
        start.countDown();
        pool.shutdown();
        pool.awaitTermination(60, TimeUnit.SECONDS);
        long ms = (System.nanoTime() - t0) / 1_000_000;

        long bookings = bookingRepository.countBySeatId(seat.getId());
        int available = eventRepository.findById(event.id()).orElseThrow().getAvailableSeats();

        System.out.println("=========== " + label + " ===========");
        System.out.println("won=" + won + "  rejected(saw BOOKED)=" + taken
                + "  conflict(DB-level)=" + conflict + "  unexpected=" + other);
        System.out.println("bookings in DB=" + bookings + "  availableSeats=" + available
                + "  time=" + ms + " ms");
        System.out.println("==========================================");

        assertThat(bookings).isEqualTo(1);
        assertThat(available).isEqualTo(0);
        assertThat(other.get()).isZero();
    }
}