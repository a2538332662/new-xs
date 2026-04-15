package com.clashcube.api.dto;

public record SkuDto(
    long id,
    String skuCode,
    String name,
    String color,
    String storage,
    int priceCents,
    String currency,
    boolean active
) {}

