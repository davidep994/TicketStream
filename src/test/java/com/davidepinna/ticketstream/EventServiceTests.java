package com.davidepinna.ticketstream;

import com.davidepinna.ticketstream.dto.CreateEventRequest;
import com.davidepinna.ticketstream.dto.RegisterRequest;
import com.davidepinna.ticketstream.model.UserRole;
import com.davidepinna.ticketstream.security.AuthenticatedUser;
import com.davidepinna.ticketstream.service.AuthService;
import com.davidepinna.ticketstream.service.EventService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EventServiceTests {

    @MockitoBean
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private EventService eventService;

    @Autowired
    private AuthService authService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsEventWithGeneratedSeatMap() {
        var organizer = authService.register(new RegisterRequest(
                "Davide Organizer", "organizer@example.ch", "strong-password-123", UserRole.ORGANIZER));
        var principal = new AuthenticatedUser(organizer.userId(), organizer.email(), organizer.role());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        var event = eventService.create(new CreateEventRequest(
                "Zurich Film Night", "Kino Corso", "Zürich",
                Instant.now().plus(30, ChronoUnit.DAYS),
                "Synthetic demo event", 5, 10, new BigDecimal("18.00")));

        assertEquals(50, event.totalSeats());
        assertEquals(50, event.availableSeats());
        var seats = eventService.seats(event.id());
        assertEquals("A1", seats.getFirst().label());
        assertEquals("E10", seats.getLast().label());
    }
}
