package com.davidepinna.ticketstream.service;

import com.davidepinna.ticketstream.dto.CreateEventRequest;
import com.davidepinna.ticketstream.dto.EventResponse;
import com.davidepinna.ticketstream.dto.SeatResponse;
import com.davidepinna.ticketstream.exception.ResourceNotFoundException;
import com.davidepinna.ticketstream.model.Event;
import com.davidepinna.ticketstream.model.Seat;
import com.davidepinna.ticketstream.model.SeatStatus;
import com.davidepinna.ticketstream.repository.EventRepository;
import com.davidepinna.ticketstream.repository.SeatRepository;
import com.davidepinna.ticketstream.repository.UserAccountRepository;
import com.davidepinna.ticketstream.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUser currentUser;
    private final SeatLockService seatLockService;

    public EventService(EventRepository eventRepository, SeatRepository seatRepository,
                        UserAccountRepository userAccountRepository, CurrentUser currentUser,
                        SeatLockService seatLockService) {
        this.eventRepository = eventRepository;
        this.seatRepository = seatRepository;
        this.userAccountRepository = userAccountRepository;
        this.currentUser = currentUser;
        this.seatLockService = seatLockService;
    }

    @Transactional
    public EventResponse create(CreateEventRequest request) {
        Event event = new Event();
        event.setOrganizer(userAccountRepository.getReferenceById(currentUser.userId()));
        event.setName(request.name().trim());
        event.setVenue(request.venue().trim());
        event.setCity(request.city().trim());
        event.setStartsAt(request.startsAt());
        event.setDescription(request.description());
        eventRepository.save(event);

        List<Seat> seats = new ArrayList<>();
        for (int row = 0; row < request.rows(); row++) {
            String rowLabel = String.valueOf((char) ('A' + row));
            for (int number = 1; number <= request.seatsPerRow(); number++) {
                Seat seat = new Seat();
                seat.setEvent(event);
                seat.setRowLabel(rowLabel);
                seat.setSeatNumber(number);
                seat.setLabel(rowLabel + number);
                seat.setPrice(request.seatPrice());
                seat.setStatus(SeatStatus.AVAILABLE);
                seats.add(seat);
            }
        }
        seatRepository.saveAll(seats);
        return EventResponse.from(event, seats.size(), seats.size());
    }

    @Transactional(readOnly = true)
    public List<EventResponse> list() {
        return eventRepository.findAll().stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public EventResponse get(Long eventId) {
        return response(requireEvent(eventId));
    }

    @Transactional(readOnly = true)
    public List<SeatResponse> seats(Long eventId) {
        requireEvent(eventId);
        List<Seat> seats = seatRepository.findAllByEventIdOrderByRowLabelAscSeatNumberAsc(eventId);
        java.util.Set<Long> locked = seatLockService.lockedSeatIds(
                eventId, seats.stream().map(Seat::getId).toList());
        return seats.stream()
                .map(seat -> SeatResponse.from(seat,
                        seat.getStatus() == SeatStatus.SOLD ? "SOLD"
                                : locked.contains(seat.getId()) ? "LOCKED" : "AVAILABLE"))
                .toList();
    }

    private EventResponse response(Event event) {
        long total = seatRepository.findAllByEventIdOrderByRowLabelAscSeatNumberAsc(event.getId()).size();
        long available = seatRepository.countByEventIdAndStatus(event.getId(), SeatStatus.AVAILABLE);
        return EventResponse.from(event, total, available);
    }

    private Event requireEvent(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", eventId));
    }
}
