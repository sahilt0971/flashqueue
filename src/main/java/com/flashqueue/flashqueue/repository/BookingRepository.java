package com.flashqueue.flashqueue.repository;

import com.flashqueue.flashqueue.Entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    long countBySeatId(Long seatId);

    List<Booking> findByUserEmail(String email);
}