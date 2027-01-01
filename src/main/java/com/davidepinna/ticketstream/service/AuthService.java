package com.davidepinna.ticketstream.service;

import com.davidepinna.ticketstream.dto.AuthResponse;
import com.davidepinna.ticketstream.dto.LoginRequest;
import com.davidepinna.ticketstream.dto.RegisterRequest;
import com.davidepinna.ticketstream.exception.ConflictException;
import com.davidepinna.ticketstream.exception.UnauthorizedException;
import com.davidepinna.ticketstream.model.UserAccount;
import com.davidepinna.ticketstream.repository.UserAccountRepository;
import com.davidepinna.ticketstream.security.CurrentUser;
import com.davidepinna.ticketstream.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUser currentUser;

    public AuthService(UserAccountRepository userAccountRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       CurrentUser currentUser) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentUser = currentUser;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userAccountRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already registered");
        }
        UserAccount user = new UserAccount();
        user.setDisplayName(request.displayName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setEnabled(true);
        userAccountRepository.save(user);
        return AuthResponse.from(jwtService.createToken(user), user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(UserAccount::isEnabled)
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return AuthResponse.from(jwtService.createToken(user), user);
    }

    @Transactional(readOnly = true)
    public AuthResponse me() {
        UserAccount user = userAccountRepository.findById(currentUser.userId())
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        return AuthResponse.from(null, user);
    }
}
