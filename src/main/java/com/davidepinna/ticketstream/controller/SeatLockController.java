package com.davidepinna.ticketstream.controller;

import com.davidepinna.ticketstream.dto.SeatHoldResponse;
import com.davidepinna.ticketstream.service.SeatLockService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SeatLockController {

    private final SeatLockService seatLockService;

    public SeatLockController(SeatLockService seatLockService) {
        this.seatLockService = seatLockService;
    }

    @PostMapping("/events/{eventId}/seats/{seatId}/hold")
    @ResponseStatus(HttpStatus.CREATED)
    public SeatHoldResponse hold(@PathVariable Long eventId, @PathVariable Long seatId) {
        return seatLockService.hold(eventId, seatId);
    }

    @PostMapping("/reservations/{reservationId}/release")
    public SeatHoldResponse release(@PathVariable Long reservationId) {
        return seatLockService.release(reservationId);
    }

    @GetMapping("/reservations/me")
    public List<SeatHoldResponse> myReservations() {
        return seatLockService.myReservations();
    }
}
