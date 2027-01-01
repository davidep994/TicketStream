package com.davidepinna.ticketstream.service;

import com.davidepinna.ticketstream.model.ReservationStatus;
import com.davidepinna.ticketstream.repository.ReservationRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class ExpiredHoldJob {

    private final ReservationRepository reservationRepository;
    private final SeatLockService seatLockService;

    public ExpiredHoldJob(ReservationRepository reservationRepository, SeatLockService seatLockService) {
        this.reservationRepository = reservationRepository;
        this.seatLockService = seatLockService;
    }

    @Scheduled(fixedDelayString = "${ticketstream.seat-lock.expiry-check-ms:30000}")
    @Transactional
    public void expireHeldReservations() {
        reservationRepository.findAllByStatusAndExpiresAtBefore(ReservationStatus.HELD, Instant.now())
                .forEach(reservation -> {
                    reservation.setStatus(ReservationStatus.EXPIRED);
                    reservationRepository.save(reservation);
                    seatLockService.broadcast(reservation.getSeat(), "AVAILABLE", null);
                });
    }
}
