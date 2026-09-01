package com.cmms.dto.workorder;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record WorkOrderRequest(
        @NotNull Long assetId,
        Long workRequestId,
        String type,
        String priority,
        Long assignedTo,
        LocalDate scheduledDate,
        LocalDate dueDate,
        String description
) {
}
