package com.cmms.reporting;

import java.math.BigDecimal;

public record MaintenanceCostSummaryDto(
        Long assetId,
        String assetTag,
        BigDecimal laborCost,
        BigDecimal materialCost,
        BigDecimal otherCost,
        BigDecimal totalCost,
        long workOrderCount
) {
}
