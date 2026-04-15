package com.clashcube.api.dto;

public record CreatePaymentResponse(
    long paymentId,
    String paymentNo,
    String status,
    int amountCents,
    String currency
) {}

