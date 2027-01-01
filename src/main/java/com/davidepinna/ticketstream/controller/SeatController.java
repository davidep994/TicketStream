package com.davidepinna.ticketstream.controller;

import com.davidepinna.ticketstream.service.SeatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
public class SeatController {

    @Autowired
    private SeatService seatService;

    @PostMapping("/api/seats/{seatId}/lock")
    public ResponseEntity<String> lockSeat(@PathVariable String seatId, @RequestParam String username) {
        boolean locked = seatService.lockSeat(seatId, username);

        if (locked) {
            return ResponseEntity.ok("Butaca bloqueada");
        } else {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Butaca ya ocupada");
        }
    }
}
