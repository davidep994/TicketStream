package com.davidepinna.ticketstream.security;

import com.davidepinna.ticketstream.model.UserRole;

public record AuthenticatedUser(Long userId, String email, UserRole role) {}
