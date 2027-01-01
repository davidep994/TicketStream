package com.davidepinna.ticketstream;

import com.davidepinna.ticketstream.dto.ConfirmPaymentRequest;
import com.davidepinna.ticketstream.dto.CreateEventRequest;
import com.davidepinna.ticketstream.dto.RegisterRequest;
import com.davidepinna.ticketstream.model.PaymentStatus;
import com.davidepinna.ticketstream.model.ReservationStatus;
import com.davidepinna.ticketstream.model.UserRole;
import com.davidepinna.ticketstream.security.AuthenticatedUser;
import com.davidepinna.ticketstream.service.AuthService;
import com.davidepinna.ticketstream.service.EventService;
import com.davidepinna.ticketstream.service.PaymentService;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PaymentServiceTests {

    @MockitoBean
    private StringRedisTemplate redisTemplate;

    @Autowired private AuthService authService;
    @Autowired private EventService eventService;
    @Autowired private SeatLockService seatLockService;
    @Autowired private PaymentService paymentService;

    private final AtomicReference<String> lockValue = new AtomicReference<>();

    @BeforeEach
    @SuppressWarnings("unchecked")
    void mockRedis() {
        ValueOperations<String, String> values = org.mockito.Mockito.mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenAnswer(invocation -> lockValue.compareAndSet(null, invocation.getArgument(1)));
        when(values.get(anyString())).thenAnswer(invocation -> lockValue.get());
        when(values.multiGet(anyCollection())).thenAnswer(invocation -> {
            java.util.Collection<?> keys = invocation.getArgument(0);
            return keys.stream().map(key -> lockValue.get()).toList();
        });
        when(redisTemplate.hasKey(anyString())).thenAnswer(invocation -> lockValue.get() != null);
        when(redisTemplate.execute(any(), any(), anyString()))
                .thenAnswer(invocation -> {
                    lockValue.set(null);
                    return 1L;
                });
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void paymentConfirmsSeatOnceAndReplayIsIdempotent() {
        var organizer = authService.register(new RegisterRequest(
                "Organizer", "pay-organizer@example.ch", "strong-password-123", UserRole.ORGANIZER));
        authenticate(organizer.userId(), organizer.email(), organizer.role());
        var event = eventService.create(new CreateEventRequest(
                "Payment Test", "Kino Corso", "Zürich", Instant.now().plus(10, ChronoUnit.DAYS),
                null, 2, 5, new BigDecimal("18.00")));
        Long seatId = eventService.seats(event.id()).getFirst().id();

        var customer = authService.register(new RegisterRequest(
                "Anna", "pay-anna@example.ch", "strong-password-123", UserRole.CUSTOMER));
        authenticate(customer.userId(), customer.email(), customer.role());
        var hold = seatLockService.hold(event.id(), seatId);

        var declined = paymentService.confirm(hold.reservationId(), "pay-declined-1",
                new ConfirmPaymentRequest(hold.lockToken(), "demo_declined"));
        assertEquals(PaymentStatus.DECLINED, declined.paymentStatus());
        assertEquals(ReservationStatus.HELD, declined.reservationStatus());

        var confirmed = paymentService.confirm(hold.reservationId(), "pay-success-1",
                new ConfirmPaymentRequest(hold.lockToken(), "demo_success"));
        assertEquals(PaymentStatus.SUCCEEDED, confirmed.paymentStatus());
        assertEquals(ReservationStatus.CONFIRMED, confirmed.reservationStatus());
        assertFalse(confirmed.replayed());
        assertEquals("SOLD", eventService.seats(event.id()).getFirst().status());

        var replay = paymentService.confirm(hold.reservationId(), "pay-success-1",
                new ConfirmPaymentRequest(hold.lockToken(), "demo_success"));
        assertEquals(confirmed.paymentId(), replay.paymentId());
        assertTrue(replay.replayed());
    }

    private void authenticate(Long userId, String email, UserRole role) {
        var principal = new AuthenticatedUser(userId, email, role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }
}
