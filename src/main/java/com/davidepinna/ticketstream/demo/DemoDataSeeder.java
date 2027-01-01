package com.davidepinna.ticketstream.demo;

import com.davidepinna.ticketstream.dto.CreateEventRequest;
import com.davidepinna.ticketstream.model.Reservation;
import com.davidepinna.ticketstream.model.ReservationStatus;
import com.davidepinna.ticketstream.model.SeatStatus;
import com.davidepinna.ticketstream.repository.EventRepository;
import com.davidepinna.ticketstream.repository.ReservationRepository;
import com.davidepinna.ticketstream.repository.SeatRepository;
import com.davidepinna.ticketstream.service.EventService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "ticketstream.demo.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;
    private final ReservationRepository reservationRepository;
    private final EventService eventService;

    public DemoDataSeeder(EventRepository eventRepository,
                          SeatRepository seatRepository,
                          ReservationRepository reservationRepository,
                          EventService eventService) {
        this.eventRepository = eventRepository;
        this.seatRepository = seatRepository;
        this.reservationRepository = reservationRepository;
        this.eventService = eventService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (eventRepository.count() > 0) {
            return;
        }
        var created = eventService.create(new CreateEventRequest(
                "Zurich Film Night",
                "Kino Corso",
                "Zürich",
                Instant.now().plus(21, ChronoUnit.DAYS),
                "Synthetic demo event for real-time seat reservation.",
                8, 12, new BigDecimal("18.00")));
        var event = eventRepository.getReferenceById(created.id());
        Set<String> soldLabels = Set.of("C5", "C6", "D6", "D7", "E6");
        seatRepository.findAllByEventIdOrderByRowLabelAscSeatNumberAsc(created.id()).stream()
                .filter(seat -> soldLabels.contains(seat.getLabel()))
                .forEach(seat -> {
                    seat.setStatus(SeatStatus.SOLD);
                    seatRepository.save(seat);
                    Reservation reservation = new Reservation();
                    reservation.setEvent(event);
                    reservation.setSeat(seat);
                    reservation.setCustomerName("Demo Customer");
                    reservation.setCustomerEmail("demo@tickets.davidepinna.dev");
                    reservation.setStatus(ReservationStatus.CONFIRMED);
                    reservation.setIdempotencyKey("demo-" + seat.getLabel());
                    reservation.setTotalAmount(seat.getPrice());
                    reservationRepository.save(reservation);
                });
    }
}
