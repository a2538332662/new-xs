package com.clashcube.api.dto;

import java.time.Instant;
import java.util.List;

public record OrderDetailDto(
    long id,
    String orderNo,
    String status,
    int amountCents,
    String currency,
    String receiverName,
    String receiverPhone,
    String receiverAddress,
    String shippingStatus,
    String carrier,
    String trackingNo,
    Instant shippedAt,
    Instant deliveredAt,
    List<OrderItemDto> items
) {}
