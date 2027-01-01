package com.davidepinna.ticketstream.demo;

import com.davidepinna.ticketstream.dto.CreateEventRequest;
import com.davidepinna.ticketstream.model.Reservation;
import com.davidepinna.ticketstream.model.ReservationStatus;
import com.davidepinna.ticketstream.model.SeatStatus;
import com.davidepinna.ticketstream.model.UserAccount;
import com.davidepinna.ticketstream.model.UserRole;
import com.davidepinna.ticketstream.repository.EventRepository;
import com.davidepinna.ticketstream.repository.ReservationRepository;
import com.davidepinna.ticketstream.repository.SeatRepository;
import com.davidepinna.ticketstream.repository.UserAccountRepository;
import com.davidepinna.ticketstream.security.AuthenticatedUser;
import com.davidepinna.ticketstream.service.EventService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "ticketstream.demo.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;
    private final ReservationRepository reservationRepository;
    private final EventService eventService;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(EventRepository eventRepository,
                          SeatRepository seatRepository,
                          ReservationRepository reservationRepository,
                          EventService eventService,
                          UserAccountRepository userAccountRepository,
                          PasswordEncoder passwordEncoder) {
        this.eventRepository = eventRepository;
        this.seatRepository = seatRepository;
        this.reservationRepository = reservationRepository;
        this.eventService = eventService;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (eventRepository.count() > 0) {
            return;
        }
        UserAccount organizer = createDemoUser("Demo Organizer", "organizer@tickets.davidepinna.dev", UserRole.ORGANIZER);
        UserAccount customer = createDemoUser("Demo Customer", "demo@tickets.davidepinna.dev", UserRole.CUSTOMER);
        var principal = new AuthenticatedUser(organizer.getId(), organizer.getEmail(), organizer.getRole());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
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
                    reservation.setUser(customer);
                    reservation.setCustomerName("Demo Customer");
                    reservation.setCustomerEmail("demo@tickets.davidepinna.dev");
                    reservation.setStatus(ReservationStatus.CONFIRMED);
                    reservation.setIdempotencyKey("demo-" + seat.getLabel());
                    reservation.setTotalAmount(seat.getPrice());
                    reservationRepository.save(reservation);
                });
        SecurityContextHolder.clearContext();
    }

    private UserAccount createDemoUser(String displayName, String email, UserRole role) {
        return userAccountRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            UserAccount user = new UserAccount();
            user.setDisplayName(displayName);
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode("ticketstream-demo-2027"));
            user.setRole(role);
            user.setEnabled(true);
            return userAccountRepository.save(user);
        });
    }
}
