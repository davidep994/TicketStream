package com.davidepinna.ticketstream.dto;

import java.time.Instant;

public record SeatStatusMessage(Long eventId, Long seatId, String seatLabel, String status, Instant expiresAt) {}
