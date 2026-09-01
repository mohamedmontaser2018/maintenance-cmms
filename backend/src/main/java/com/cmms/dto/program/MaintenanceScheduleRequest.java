package com.cmms.dto.program;

import com.cmms.validation.ValidScheduleTrigger;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

@ValidScheduleTrigger
public record MaintenanceScheduleRequest(
        @NotNull Long programId,
        @NotNull Long assetId,
        @NotBlank String name,
        @NotBlank String triggerType,
        Integer calendarIntervalDays,
        LocalDate nextDueDate,
        Long meterId,
        BigDecimal meterThresholdValue,
        String workOrderNotes
) {
}
