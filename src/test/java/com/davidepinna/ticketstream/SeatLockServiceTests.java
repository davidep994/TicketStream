package com.davidepinna.ticketstream;

import com.davidepinna.ticketstream.dto.CreateEventRequest;
import com.davidepinna.ticketstream.dto.RegisterRequest;
import com.davidepinna.ticketstream.exception.ConflictException;
import com.davidepinna.ticketstream.model.ReservationStatus;
import com.davidepinna.ticketstream.model.UserRole;
import com.davidepinna.ticketstream.security.AuthenticatedUser;
import com.davidepinna.ticketstream.service.AuthService;
import com.davidepinna.ticketstream.service.EventService;
import com.davidepinna.ticketstream.service.SeatLockService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SeatLockServiceTests {

    @MockitoBean
    private StringRedisTemplate redisTemplate;

    @Autowired private AuthService authService;
    @Autowired private EventService eventService;
    @Autowired private SeatLockService seatLockService;

    private final AtomicBoolean locked = new AtomicBoolean(false);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void mockRedis() {
        ValueOperations<String, String> values = org.mockito.Mockito.mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenAnswer(invocation -> locked.compareAndSet(false, true));
        when(values.multiGet(anyCollection())).thenAnswer(invocation -> {
            java.util.Collection<?> keys = invocation.getArgument(0);
            return keys.stream().map(key -> locked.get() ? "locked" : null).toList();
        });
        when(redisTemplate.hasKey(anyString())).thenAnswer(invocation -> locked.get());
        when(redisTemplate.execute(any(), any(), anyString()))
                .thenAnswer(invocation -> {
                    locked.set(false);
                    return 1L;
                });
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void onlyOneCustomerCanHoldSeatAndOwnerCanRelease() {
        var organizer = authService.register(new RegisterRequest(
                "Organizer", "lock-organizer@example.ch", "strong-password-123", UserRole.ORGANIZER));
        authenticate(organizer.userId(), organizer.email(), organizer.role());
        var event = eventService.create(new CreateEventRequest(
                "Lock Test", "Kino Corso", "Zürich", Instant.now().plus(10, ChronoUnit.DAYS),
                null, 2, 5, new BigDecimal("18.00")));
        Long seatId = eventService.seats(event.id()).getFirst().id();

        var anna = authService.register(new RegisterRequest(
                "Anna", "lock-anna@example.ch", "strong-password-123", UserRole.CUSTOMER));
        authenticate(anna.userId(), anna.email(), anna.role());
        var hold = seatLockService.hold(event.id(), seatId);
        assertEquals(ReservationStatus.HELD, hold.status());
        assertEquals("LOCKED", eventService.seats(event.id()).getFirst().status());

        var lukas = authService.register(new RegisterRequest(
                "Lukas", "lock-lukas@example.ch", "strong-password-123", UserRole.CUSTOMER));
        authenticate(lukas.userId(), lukas.email(), lukas.role());
        assertThrows(ConflictException.class, () -> seatLockService.hold(event.id(), seatId));

        authenticate(anna.userId(), anna.email(), anna.role());
        var released = seatLockService.release(hold.reservationId());
        assertEquals(ReservationStatus.CANCELLED, released.status());
        assertEquals("AVAILABLE", eventService.seats(event.id()).getFirst().status());
    }

    private void authenticate(Long userId, String email, UserRole role) {
        var principal = new AuthenticatedUser(userId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }
}
