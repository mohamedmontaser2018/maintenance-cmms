package com.cmms.dto.workorder;

import java.time.LocalDate;

/** Dispatcher (web) edit of the shared fields on a work order. */
public record WorkOrderUpdateRequest(
        String status,
        String priority,
        Long assignedTo,
        LocalDate scheduledDate
) {
}
