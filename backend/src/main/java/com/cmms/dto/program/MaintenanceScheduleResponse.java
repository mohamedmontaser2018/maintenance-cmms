package com.cmms.dto.program;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MaintenanceScheduleResponse(
        Long id,
        Long programId,
        Long assetId,
        String name,
        String triggerType,
        Integer calendarIntervalDays,
        LocalDate nextDueDate,
        Long meterId,
        BigDecimal meterThresholdValue,
        BigDecimal lastTriggeredAtReading,
        LocalDateTime lastTriggeredAt,
        String status,
        Long version
) {
}
