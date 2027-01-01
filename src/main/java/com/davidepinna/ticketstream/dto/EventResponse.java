package com.davidepinna.ticketstream.dto;

import com.davidepinna.ticketstream.model.Event;

import java.time.Instant;

public record EventResponse(Long id, String name, String venue, String city, Instant startsAt,
                            String description, long totalSeats, long availableSeats) {
    public static EventResponse from(Event event, long totalSeats, long availableSeats) {
        return new EventResponse(event.getId(), event.getName(), event.getVenue(), event.getCity(),
                event.getStartsAt(), event.getDescription(), totalSeats, availableSeats);
    }
}
