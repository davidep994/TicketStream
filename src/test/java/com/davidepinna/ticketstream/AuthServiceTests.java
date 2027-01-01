package com.davidepinna.ticketstream;

import com.davidepinna.ticketstream.dto.LoginRequest;
import com.davidepinna.ticketstream.dto.RegisterRequest;
import com.davidepinna.ticketstream.exception.ConflictException;
import com.davidepinna.ticketstream.exception.UnauthorizedException;
import com.davidepinna.ticketstream.model.UserRole;
import com.davidepinna.ticketstream.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthServiceTests {

    @MockitoBean
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private AuthService authService;

    @Test
    void registerAndLoginWithRoles() {
        var registered = authService.register(new RegisterRequest(
                "Anna Customer", "anna@example.ch", "strong-password-123", UserRole.CUSTOMER));
        assertFalse(registered.token().isBlank());
        assertEquals(UserRole.CUSTOMER, registered.role());

        var login = authService.login(new LoginRequest("anna@example.ch", "strong-password-123"));
        assertEquals(registered.userId(), login.userId());
        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("anna@example.ch", "wrong-password")));
        assertThrows(ConflictException.class,
                () -> authService.register(new RegisterRequest(
                        "Anna Again", "anna@example.ch", "strong-password-123", UserRole.CUSTOMER)));
    }
}
