package com.cmms.dto.workorder;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResourceResponse(
        Long id,
        Long workOrderId,
        Long technicianId,
        BigDecimal laborHours,
        BigDecimal hourlyRate,
        LocalDate workDate,
        String source,
        String status
) {
}
