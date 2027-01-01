package com.davidepinna.ticketstream.controller;

import com.davidepinna.ticketstream.dto.CreateEventRequest;
import com.davidepinna.ticketstream.dto.EventResponse;
import com.davidepinna.ticketstream.dto.SeatResponse;
import com.davidepinna.ticketstream.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody CreateEventRequest request) {
        return eventService.create(request);
    }

    @GetMapping
    public List<EventResponse> list() {
        return eventService.list();
    }

    @GetMapping("/{eventId}")
    public EventResponse get(@PathVariable Long eventId) {
        return eventService.get(eventId);
    }

    @GetMapping("/{eventId}/seats")
    public List<SeatResponse> seats(@PathVariable Long eventId) {
        return eventService.seats(eventId);
    }
}
