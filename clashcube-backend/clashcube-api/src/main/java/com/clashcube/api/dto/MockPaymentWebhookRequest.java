package com.clashcube.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MockPaymentWebhookRequest(
    @NotNull Long paymentId,
    @NotBlank String eventId,
    @NotBlank String providerTradeNo
) {}

