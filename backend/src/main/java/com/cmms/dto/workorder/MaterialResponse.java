package com.cmms.dto.workorder;

import java.math.BigDecimal;

public record MaterialResponse(
        Long id,
        Long workOrderId,
        String itemDescription,
        BigDecimal quantity,
        BigDecimal unitCost,
        String source,
        String status
) {
}
