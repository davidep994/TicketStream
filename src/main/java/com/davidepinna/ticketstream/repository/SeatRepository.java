package com.davidepinna.ticketstream.repository;

import com.davidepinna.ticketstream.model.Seat;
import com.davidepinna.ticketstream.model.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findAllByEventIdOrderByRowLabelAscSeatNumberAsc(Long eventId);
    Optional<Seat> findByIdAndEventId(Long id, Long eventId);
    long countByEventIdAndStatus(Long eventId, SeatStatus status);
}
