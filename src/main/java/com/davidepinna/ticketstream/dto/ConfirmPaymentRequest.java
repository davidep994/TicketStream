package com.davidepinna.ticketstream.dto;

import jakarta.validation.constraints.NotBlank;

public record ConfirmPaymentRequest(
        @NotBlank String lockToken,
        @NotBlank String paymentMethodToken
) {}
