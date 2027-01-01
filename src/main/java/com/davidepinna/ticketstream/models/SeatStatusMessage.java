package com.davidepinna.ticketstream.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SeatStatusMessage {
    private String seatId;
    private String status;
    private String username;
}