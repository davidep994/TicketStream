package com.davidepinna.ticketstream.dto;

import com.davidepinna.ticketstream.model.Payment;
import com.davidepinna.ticketstream.model.PaymentStatus;
import com.davidepinna.ticketstream.model.ReservationStatus;

import java.math.BigDecimal;

public record PaymentResponse(
        Long paymentId,
        Long reservationId,
        Long eventId,
        String seatLabel,
        PaymentStatus paymentStatus,
        ReservationStatus reservationStatus,
        BigDecimal amount,
        String currency,
        String providerReference,
        boolean replayed
) {
    public static PaymentResponse from(Payment payment, boolean replayed) {
        return new PaymentResponse(
                payment.getId(), payment.getReservation().getId(),
                payment.getReservation().getEvent().getId(),
                payment.getReservation().getSeat().getLabel(),
                payment.getStatus(), payment.getReservation().getStatus(),
                payment.getAmount(), payment.getCurrency(), payment.getProviderReference(), replayed);
    }
}
