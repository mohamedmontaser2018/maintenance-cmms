package com.cmms.dto.workorder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MeterReadingResponse(
        Long id,
        Long assetMeterId,
        BigDecimal readingValue,
        LocalDateTime readingDate,
        String source,
        Long generatedWorkOrderId
) {
}
