package com.davidepinna.ticketstream.service;

import com.davidepinna.ticketstream.dto.SeatHoldResponse;
import com.davidepinna.ticketstream.dto.SeatStatusMessage;
import com.davidepinna.ticketstream.exception.ConflictException;
import com.davidepinna.ticketstream.exception.ResourceNotFoundException;
import com.davidepinna.ticketstream.model.Reservation;
import com.davidepinna.ticketstream.model.ReservationStatus;
import com.davidepinna.ticketstream.model.Seat;
import com.davidepinna.ticketstream.model.SeatStatus;
import com.davidepinna.ticketstream.model.UserAccount;
import com.davidepinna.ticketstream.repository.ReservationRepository;
import com.davidepinna.ticketstream.repository.SeatRepository;
import com.davidepinna.ticketstream.repository.UserAccountRepository;
import com.davidepinna.ticketstream.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.UUID;

@Service
public class SeatLockService {

    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redisTemplate;
    private final SimpMessagingTemplate messagingTemplate;
    private final SeatRepository seatRepository;
    private final ReservationRepository reservationRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUser currentUser;
    private final Duration lockTtl;

    public SeatLockService(StringRedisTemplate redisTemplate,
                           SimpMessagingTemplate messagingTemplate,
                           SeatRepository seatRepository,
                           ReservationRepository reservationRepository,
                           UserAccountRepository userAccountRepository,
                           CurrentUser currentUser,
                           @Value("${ticketstream.seat-lock.ttl-seconds}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.messagingTemplate = messagingTemplate;
        this.seatRepository = seatRepository;
        this.reservationRepository = reservationRepository;
        this.userAccountRepository = userAccountRepository;
        this.currentUser = currentUser;
        this.lockTtl = Duration.ofSeconds(ttlSeconds);
    }

    @Transactional
    public SeatHoldResponse hold(Long eventId, Long seatId) {
        Seat seat = seatRepository.findByIdAndEventId(seatId, eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat", seatId));
        if (seat.getStatus() == SeatStatus.SOLD) {
            throw new ConflictException("Seat " + seat.getLabel() + " is already sold");
        }
        UserAccount user = userAccountRepository.findById(currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", currentUser.userId()));
        String token = UUID.randomUUID().toString();
        String lockValue = user.getId() + ":" + token;
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey(eventId, seatId), lockValue, lockTtl);
        if (!Boolean.TRUE.equals(acquired)) {
            throw new ConflictException("Seat " + seat.getLabel() + " is currently held by another customer");
        }
        try {
            Reservation reservation = new Reservation();
            reservation.setEvent(seat.getEvent());
            reservation.setSeat(seat);
            reservation.setUser(user);
            reservation.setCustomerName(user.getDisplayName());
            reservation.setCustomerEmail(user.getEmail());
            reservation.setStatus(ReservationStatus.HELD);
            reservation.setLockToken(token);
            reservation.setExpiresAt(Instant.now().plus(lockTtl));
            reservation.setTotalAmount(seat.getPrice());
            reservationRepository.save(reservation);
            broadcast(seat, "LOCKED", reservation.getExpiresAt());
            return SeatHoldResponse.from(reservation);
        } catch (RuntimeException ex) {
            releaseRedisLock(eventId, seatId, lockValue);
            throw ex;
        }
    }

    @Transactional
    public SeatHoldResponse release(Long reservationId) {
        Reservation reservation = requireOwnReservation(reservationId);
        if (reservation.getStatus() != ReservationStatus.HELD) {
            throw new ConflictException("Only a held reservation can be released");
        }
        String lockValue = reservation.getUser().getId() + ":" + reservation.getLockToken();
        releaseRedisLock(reservation.getEvent().getId(), reservation.getSeat().getId(), lockValue);
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setExpiresAt(null);
        reservationRepository.save(reservation);
        broadcast(reservation.getSeat(), "AVAILABLE", null);
        return SeatHoldResponse.from(reservation);
    }

    @Transactional(readOnly = true)
    public List<SeatHoldResponse> myReservations() {
        return reservationRepository.findAllByUserIdOrderByCreatedAtDesc(currentUser.userId())
                .stream().map(SeatHoldResponse::from).toList();
    }

    public String currentLockValue(Long eventId, Long seatId) {
        return redisTemplate.opsForValue().get(lockKey(eventId, seatId));
    }

    public boolean isLocked(Long eventId, Long seatId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(lockKey(eventId, seatId)));
    }

    public Set<Long> lockedSeatIds(Long eventId, List<Long> seatIds) {
        if (seatIds.isEmpty()) return Set.of();
        List<String> keys = seatIds.stream().map(seatId -> lockKey(eventId, seatId)).toList();
        var operations = redisTemplate.opsForValue();
        if (operations == null) return Set.of();
        List<String> values = operations.multiGet(keys);
        if (values == null || values.isEmpty()) return Set.of();
        return IntStream.range(0, Math.min(seatIds.size(), values.size()))
                .filter(index -> values.get(index) != null)
                .mapToObj(seatIds::get)
                .collect(Collectors.toSet());
    }

    public String lockKey(Long eventId, Long seatId) {
        return "ticketstream:event:" + eventId + ":seat:" + seatId + ":lock";
    }

    public void releaseRedisLock(Long eventId, Long seatId, String lockValue) {
        redisTemplate.execute(RELEASE_SCRIPT, List.of(lockKey(eventId, seatId)), lockValue);
    }

    public void broadcast(Seat seat, String status, Instant expiresAt) {
        messagingTemplate.convertAndSend(
                "/topic/events/" + seat.getEvent().getId() + "/seats",
                new SeatStatusMessage(seat.getEvent().getId(), seat.getId(), seat.getLabel(), status, expiresAt));
    }

    private Reservation requireOwnReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", reservationId));
        if (reservation.getUser() == null || !reservation.getUser().getId().equals(currentUser.userId())) {
            throw new ResourceNotFoundException("Reservation", reservationId);
        }
        return reservation;
    }
}
