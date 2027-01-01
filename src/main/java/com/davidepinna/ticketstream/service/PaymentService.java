package com.davidepinna.ticketstream.service;

import com.davidepinna.ticketstream.dto.ConfirmPaymentRequest;
import com.davidepinna.ticketstream.dto.PaymentResponse;
import com.davidepinna.ticketstream.exception.ConflictException;
import com.davidepinna.ticketstream.exception.ResourceNotFoundException;
import com.davidepinna.ticketstream.model.Payment;
import com.davidepinna.ticketstream.model.PaymentStatus;
import com.davidepinna.ticketstream.model.Reservation;
import com.davidepinna.ticketstream.model.ReservationStatus;
import com.davidepinna.ticketstream.model.SeatStatus;
import com.davidepinna.ticketstream.repository.PaymentRepository;
import com.davidepinna.ticketstream.repository.ReservationRepository;
import com.davidepinna.ticketstream.repository.SeatRepository;
import com.davidepinna.ticketstream.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final SeatRepository seatRepository;
    private final SeatLockService seatLockService;
    private final CurrentUser currentUser;

    public PaymentService(PaymentRepository paymentRepository,
                          ReservationRepository reservationRepository,
                          SeatRepository seatRepository,
                          SeatLockService seatLockService,
                          CurrentUser currentUser) {
        this.paymentRepository = paymentRepository;
        this.reservationRepository = reservationRepository;
        this.seatRepository = seatRepository;
        this.seatLockService = seatLockService;
        this.currentUser = currentUser;
    }

    @Transactional
    public PaymentResponse confirm(Long reservationId, String idempotencyKey, ConfirmPaymentRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key header is required");
        }
        var existing = paymentRepository.findByIdempotencyKey(idempotencyKey.trim());
        if (existing.isPresent()) {
            Payment payment = existing.get();
            if (!payment.getUser().getId().equals(currentUser.userId())
                    || !payment.getReservation().getId().equals(reservationId)) {
                throw new ConflictException("Idempotency-Key already used for another payment");
            }
            return PaymentResponse.from(payment, true);
        }

        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", reservationId));
        if (reservation.getUser() == null || !reservation.getUser().getId().equals(currentUser.userId())) {
            throw new ResourceNotFoundException("Reservation", reservationId);
        }
        if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
            return paymentRepository.findByReservationId(reservationId)
                    .map(payment -> PaymentResponse.from(payment, true))
                    .orElseThrow(() -> new ConflictException("Reservation already confirmed"));
        }
        if (reservation.getStatus() != ReservationStatus.HELD
                || reservation.getExpiresAt() == null
                || reservation.getExpiresAt().isBefore(Instant.now())) {
            throw new ConflictException("Seat hold has expired");
        }
        if (!request.lockToken().equals(reservation.getLockToken())) {
            throw new ConflictException("Invalid seat lock token");
        }
        String expectedLockValue = reservation.getUser().getId() + ":" + reservation.getLockToken();
        String currentLockValue = seatLockService.currentLockValue(
                reservation.getEvent().getId(), reservation.getSeat().getId());
        if (!expectedLockValue.equals(currentLockValue)) {
            throw new ConflictException("Seat lock is no longer active");
        }
        if (reservation.getSeat().getStatus() == SeatStatus.SOLD) {
            throw new ConflictException("Seat is already sold");
        }

        boolean approved = "demo_success".equals(request.paymentMethodToken());
        Payment payment = new Payment();
        payment.setReservation(reservation);
        payment.setUser(reservation.getUser());
        payment.setIdempotencyKey(idempotencyKey.trim());
        payment.setStatus(approved ? PaymentStatus.SUCCEEDED : PaymentStatus.DECLINED);
        payment.setAmount(reservation.getTotalAmount());
        payment.setCurrency("CHF");
        payment.setProviderReference("demo_" + UUID.randomUUID());
        paymentRepository.save(payment);

        if (!approved) {
            return PaymentResponse.from(payment, false);
        }

        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setIdempotencyKey(idempotencyKey.trim());
        reservation.setExpiresAt(null);
        reservationRepository.save(reservation);

        var seat = reservation.getSeat();
        seat.setStatus(SeatStatus.SOLD);
        seatRepository.save(seat);

        seatLockService.releaseRedisLock(reservation.getEvent().getId(), seat.getId(), expectedLockValue);
        seatLockService.broadcast(seat, "SOLD", null);
        return PaymentResponse.from(payment, false);
    }
}
