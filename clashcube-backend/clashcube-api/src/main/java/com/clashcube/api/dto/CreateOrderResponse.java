package com.clashcube.api.dto;

public record CreateOrderResponse(
    long orderId,
    String orderNo,
    String status,
    int amountCents,
    String currency
) {}

