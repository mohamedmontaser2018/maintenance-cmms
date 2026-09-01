package com.cmms.dto.workorder;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResourceRequest(
        @NotNull Long technicianId,
        @NotNull BigDecimal laborHours,
        BigDecimal hourlyRate,
        @NotNull LocalDate workDate
) {
}
