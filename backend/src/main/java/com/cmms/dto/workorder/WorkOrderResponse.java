package com.cmms.dto.workorder;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * completedAt/updatedAt are OffsetDateTime (not LocalDateTime), serialized
 * with an explicit "Z" - unlike a bare LocalDateTime string, this is
 * unambiguous about timezone for any client. This matters beyond just being
 * good API hygiene: `updatedAt` is exactly the value a mobile client must
 * echo back as `baseUpdatedAt` on a WORK_ORDER_STATUS sync change (see
 * SyncChangeDto / SyncService), and OffsetDateTime is what that field
 * expects - a client cannot construct a valid OffsetDateTime from a
 * zone-less LocalDateTime string without already assuming a timezone.
 */
public record WorkOrderResponse(
        Long id,
        String woNumber,
        Long workRequestId,
        Long scheduleId,
        Long assetId,
        String assetTag,
        String type,
        String priority,
        Long assignedTo,
        String assignedToUsername,
        LocalDate scheduledDate,
        LocalDate dueDate,
        String description,
        String completionNotes,
        OffsetDateTime completedAt,
        String status,
        Long version,
        OffsetDateTime updatedAt
) {
}
