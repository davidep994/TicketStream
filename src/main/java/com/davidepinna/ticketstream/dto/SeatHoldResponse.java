package com.davidepinna.ticketstream.dto;

import com.davidepinna.ticketstream.model.Reservation;
import com.davidepinna.ticketstream.model.ReservationStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record SeatHoldResponse(
        Long reservationId,
        Long eventId,
        Long seatId,
        String seatLabel,
        ReservationStatus status,
        String lockToken,
        Instant expiresAt,
        BigDecimal totalAmount
) {
    public static SeatHoldResponse from(Reservation reservation) {
        return new SeatHoldResponse(
                reservation.getId(), reservation.getEvent().getId(), reservation.getSeat().getId(),
                reservation.getSeat().getLabel(), reservation.getStatus(), reservation.getLockToken(),
                reservation.getExpiresAt(), reservation.getTotalAmount());
    }
}
