package com.cmms.dto.sync;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * One offline-queued change from the mobile outbox. entityType selects which
 * fields are meaningful:
 * <ul>
 *   <li>WORK_ORDER_STATUS - workOrderId, newStatus, completionNotes, baseUpdatedAt
 *       (the work order's server updated_at the client had cached when it went
 *       offline - used to detect a concurrent server-side edit), clientChangedAt
 *       (when the technician made this edit, offline, on-device)</li>
 *   <li>WORK_ORDER_MATERIAL - workOrderId, itemDescription, quantity, unitCost</li>
 *   <li>WORK_ORDER_RESOURCE - workOrderId, technicianId, laborHours, hourlyRate, workDate</li>
 *   <li>METER_READING - assetMeterId, readingValue</li>
 * </ul>
 */
public record SyncChangeDto(
        @NotNull UUID idempotencyKey,
        long clientSeq,
        @NotBlank String entityType,
        @NotNull OffsetDateTime clientChangedAt,

        Long workOrderId,
        String newStatus,
        String completionNotes,
        OffsetDateTime baseUpdatedAt,

        String itemDescription,
        BigDecimal quantity,
        BigDecimal unitCost,

        Long technicianId,
        BigDecimal laborHours,
        BigDecimal hourlyRate,
        LocalDate workDate,

        Long assetMeterId,
        BigDecimal readingValue
) {
}
