package com.cmms.dto.workorder;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record MeterReadingRequest(
        @NotNull BigDecimal readingValue,
        /** Optional client-generated idempotency key; a fresh random one is used if omitted. */
        UUID idempotencyKey
) {
}
