package com.davidepinna.ticketstream.repository;

import com.davidepinna.ticketstream.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
    Optional<Payment> findByReservationId(Long reservationId);
}
