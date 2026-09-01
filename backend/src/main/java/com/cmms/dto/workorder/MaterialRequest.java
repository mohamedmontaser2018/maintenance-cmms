package com.cmms.dto.workorder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record MaterialRequest(
        @NotBlank String itemDescription,
        @NotNull BigDecimal quantity,
        BigDecimal unitCost
) {
}
