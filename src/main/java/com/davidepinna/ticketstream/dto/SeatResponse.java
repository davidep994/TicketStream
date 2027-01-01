package com.davidepinna.ticketstream.dto;

import com.davidepinna.ticketstream.model.Seat;

import java.math.BigDecimal;

public record SeatResponse(Long id, Long eventId, String rowLabel, Integer seatNumber,
                           String label, BigDecimal price, String status) {
    public static SeatResponse from(Seat seat) {
        return from(seat, seat.getStatus().name());
    }

    public static SeatResponse from(Seat seat, String displayStatus) {
        return new SeatResponse(seat.getId(), seat.getEvent().getId(), seat.getRowLabel(),
                seat.getSeatNumber(), seat.getLabel(), seat.getPrice(), displayStatus);
    }
}
