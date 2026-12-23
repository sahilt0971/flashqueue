package com.flashqueue.flashqueue.repository;

import com.flashqueue.flashqueue.Entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface EventRepository extends JpaRepository<Event, Long> {
    @Modifying
    @Query("update Event e set e.availableSeats = e.availableSeats - 1 " +
            "where e.id = :id and e.availableSeats > 0")
    int decrementAvailableSeats(@Param("id") Long id);    // returns rows updated (0 = sold out)

    // Updates event details only, never the seat counter
    @Modifying(clearAutomatically = true)
    @Query("update Event e set e.name = :name, e.venue = :venue, e.eventTime = :eventTime, " +
            "e.price = :price, e.category = :category, e.city = :city where e.id = :id")
    int updateDetails(@Param("id") Long id, @Param("name") String name, @Param("venue") String venue,
                      @Param("eventTime") LocalDateTime eventTime, @Param("price") BigDecimal price,
                      @Param("category") String category, @Param("city") String city);
}