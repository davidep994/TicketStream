package com.davidepinna.ticketstream;

import com.davidepinna.ticketstream.dto.CreateEventRequest;
import com.davidepinna.ticketstream.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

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

    @Test
    void createsEventWithGeneratedSeatMap() {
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
