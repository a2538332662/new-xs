package com.clashcube.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ShipOrderRequest(
    @NotNull Long orderId,
    @NotBlank String carrier,
    @NotBlank String trackingNo
) {}
