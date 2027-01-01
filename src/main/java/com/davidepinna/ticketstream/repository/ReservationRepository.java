package com.davidepinna.ticketstream.repository;

import com.davidepinna.ticketstream.model.Reservation;
import com.davidepinna.ticketstream.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    Optional<Reservation> findByIdempotencyKey(String idempotencyKey);
    boolean existsBySeatIdAndStatus(Long seatId, ReservationStatus status);
    List<Reservation> findAllByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String customerEmail);
    List<Reservation> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    List<Reservation> findAllByStatusAndExpiresAtBefore(ReservationStatus status, java.time.Instant expiresAt);
}
