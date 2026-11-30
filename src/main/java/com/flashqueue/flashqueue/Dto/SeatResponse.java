package com.flashqueue.flashqueue.Dto;

import com.flashqueue.flashqueue.Entity.Seat;
import com.flashqueue.flashqueue.Entity.SeatStatus;

public record SeatResponse(Long id, String seatNumber, SeatStatus status) {
    public static SeatResponse from(Seat s) {
        return new SeatResponse(s.getId(), s.getSeatNumber(), s.getStatus());
    }
}
