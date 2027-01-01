package com.davidepinna.ticketstream.dto;

import com.davidepinna.ticketstream.model.Seat;
import com.davidepinna.ticketstream.model.SeatStatus;

import java.math.BigDecimal;

public record SeatResponse(Long id, Long eventId, String rowLabel, Integer seatNumber,
                           String label, BigDecimal price, SeatStatus status) {
    public static SeatResponse from(Seat seat) {
        return new SeatResponse(seat.getId(), seat.getEvent().getId(), seat.getRowLabel(),
                seat.getSeatNumber(), seat.getLabel(), seat.getPrice(), seat.getStatus());
    }
}
