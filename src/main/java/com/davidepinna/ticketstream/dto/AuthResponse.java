package com.davidepinna.ticketstream.dto;

import com.davidepinna.ticketstream.model.UserAccount;
import com.davidepinna.ticketstream.model.UserRole;

public record AuthResponse(String token, Long userId, String displayName, String email, UserRole role) {
    public static AuthResponse from(String token, UserAccount user) {
        return new AuthResponse(token, user.getId(), user.getDisplayName(), user.getEmail(), user.getRole());
    }
}
