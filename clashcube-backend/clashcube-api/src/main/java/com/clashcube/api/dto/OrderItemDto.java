package com.clashcube.api.dto;

public record OrderItemDto(
    long id,
    long skuId,
    String skuCode,
    String skuName,
    int unitPriceCents,
    int quantity,
    int lineAmountCents
) {}
