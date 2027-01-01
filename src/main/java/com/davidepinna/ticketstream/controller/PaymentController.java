package com.davidepinna.ticketstream.controller;

import com.davidepinna.ticketstream.dto.ConfirmPaymentRequest;
import com.davidepinna.ticketstream.dto.PaymentResponse;
import com.davidepinna.ticketstream.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{reservationId}/confirm")
    public PaymentResponse confirm(@PathVariable Long reservationId,
                                   @RequestHeader("Idempotency-Key") String idempotencyKey,
                                   @Valid @RequestBody ConfirmPaymentRequest request) {
        return paymentService.confirm(reservationId, idempotencyKey, request);
    }
}
