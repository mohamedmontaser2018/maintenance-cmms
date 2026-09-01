package com.cmms.service;

import com.cmms.audit.AuditAction;
import com.cmms.audit.AuditService;
import com.cmms.dto.sync.SyncChangeDto;
import com.cmms.dto.sync.SyncChangeResult;
import com.cmms.dto.sync.SyncPushRequest;
import com.cmms.dto.sync.SyncPushResponse;
import com.cmms.dto.workorder.MeterReadingRequest;
import com.cmms.entity.SyncAppliedChange;
import com.cmms.entity.SyncConflict;
import com.cmms.entity.SyncDevice;
import com.cmms.entity.User;
import com.cmms.entity.WorkOrder;
import com.cmms.entity.WorkOrderMaterial;
import com.cmms.entity.WorkOrderResource;
import com.cmms.exception.ResourceNotFoundException;
import com.cmms.repository.SyncAppliedChangeRepository;
import com.cmms.repository.SyncConflictRepository;
import com.cmms.repository.SyncDeviceRepository;
import com.cmms.repository.UserRepository;
import com.cmms.repository.WorkOrderMaterialRepository;
import com.cmms.repository.WorkOrderRepository;
import com.cmms.repository.WorkOrderResourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Centerpiece #1: offline mobile sync with idempotent apply and a
 * documented, tested conflict-resolution policy.
 * <p>
 * <b>Idempotency.</b> Every queued change carries a client-generated UUID
 * (idempotencyKey). Before applying anything, applyChange() checks
 * {@link SyncAppliedChangeRepository} - the authoritative ledger of every
 * change ever applied, backed by a UNIQUE(idempotency_key) constraint. If the
 * key has been seen before, the change is reported ALREADY_APPLIED and
 * nothing is re-applied: a sync retry after a dropped connection (client
 * resubmits the exact same batch because it never received the first
 * response) is therefore safe.
 * <p>
 * <b>Conflict policy (work order shared fields: status).</b> Field-level
 * last-write-wins by wall-clock timestamp, evaluated ONLY when a concurrent
 * server-side edit is actually detected:
 * <ol>
 *   <li>Each WORK_ORDER_STATUS change carries baseUpdatedAt - the work
 *       order's server updated_at the mobile app had cached when it went
 *       offline (i.e. before the technician's local edit).</li>
 *   <li>At sync time, if the work order's CURRENT updated_at still equals
 *       baseUpdatedAt, nothing changed server-side while the technician was
 *       offline - apply the change directly, no conflict.</li>
 *   <li>If the current updated_at is AFTER baseUpdatedAt, the row WAS
 *       modified server-side (e.g. by a dispatcher on the web) while the
 *       technician was offline. This is a genuine conflict. Resolve it by
 *       comparing two wall-clock timestamps: clientChangedAt (when the
 *       technician made the offline edit, on-device) vs. the work order's
 *       current updated_at (when the server-side edit was persisted). The
 *       LATER of the two wins; the losing side's value for that field is
 *       discarded but NEVER silently - a sync_conflicts row records both
 *       values, the winner, and both timestamps, and an audit_logs entry is
 *       written too, so the conflict is always visible for manual review.</li>
 * </ol>
 * <p>
 * <b>Additive records never conflict.</b> Materials, labor resources, and
 * meter readings queued offline are inserts, not overwrites of existing
 * server state - they are always applied (subject only to the idempotency
 * check above), regardless of any concurrent server-side work order edit.
 */
@Service
@RequiredArgsConstructor
public class SyncService {

    private final SyncAppliedChangeRepository ledgerRepository;
    private final SyncConflictRepository conflictRepository;
    private final SyncDeviceRepository deviceRepository;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderMaterialRepository materialRepository;
    private final WorkOrderResourceRepository resourceRepository;
    private final UserRepository userRepository;
    private final MeterReadingService meterReadingService;
    private final AuditService auditService;

    @Transactional
    public SyncPushResponse push(SyncPushRequest request, Long technicianUserId) {
        registerDevice(request.deviceId(), technicianUserId);

        List<SyncChangeResult> results = new ArrayList<>();
        for (SyncChangeDto change : request.changes()) {
            results.add(applyChange(change, request.deviceId(), technicianUserId));
        }
        return new SyncPushResponse(results);
    }

    private void registerDevice(String deviceId, Long userId) {
        SyncDevice device = deviceRepository.findByDeviceId(deviceId).orElseGet(SyncDevice::new);
        if (device.getId() == null) {
            device.setDeviceId(deviceId);
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
            device.setUser(user);
        }
        device.setLastSyncedAt(LocalDateTime.now(ZoneOffset.UTC));
        deviceRepository.save(device);
    }

    private SyncChangeResult applyChange(SyncChangeDto change, String deviceId, Long technicianUserId) {
        Optional<SyncAppliedChange> existing = ledgerRepository.findByIdempotencyKey(change.idempotencyKey());
        if (existing.isPresent()) {
            auditService.record("Sync", existing.get().getEntityId(), AuditAction.SYNC_CHANGE_REPLAYED, null, change.idempotencyKey());
            return new SyncChangeResult(change.idempotencyKey(), "ALREADY_APPLIED",
                    "This change was already applied at " + existing.get().getAppliedAt() + "; ignored as a duplicate retry.",
                    existing.get().getEntityId());
        }

        return switch (change.entityType()) {
            case "WORK_ORDER_STATUS" -> applyWorkOrderStatusChange(change, deviceId);
            case "WORK_ORDER_MATERIAL" -> applyMaterialChange(change, deviceId, technicianUserId);
            case "WORK_ORDER_RESOURCE" -> applyResourceChange(change, deviceId);
            case "METER_READING" -> applyMeterReadingChange(change, deviceId, technicianUserId);
            default -> throw new IllegalArgumentException("Unknown sync entityType: " + change.entityType());
        };
    }

    private SyncChangeResult applyWorkOrderStatusChange(SyncChangeDto change, String deviceId) {
        WorkOrder wo = workOrderRepository.findById(change.workOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found: " + change.workOrderId()));

        // Truncated to milliseconds on both sides of every comparison below:
        // Postgres TIMESTAMPTZ stores microsecond precision, but a timestamp
        // captured in-process (e.g. immediately after a save, before any DB
        // round trip) can carry sub-microsecond Java precision, and Postgres
        // ROUNDS (not truncates) to its microsecond precision on write - so a
        // value re-read after a DB round trip can end up microseconds LARGER
        // than the same instant captured in-memory pre-write, even though
        // nothing actually changed. Comparing at microsecond granularity is
        // exactly precise enough to be fooled by that rounding; truncating
        // both operands to milliseconds (several orders of magnitude coarser
        // than the few-hundred-nanosecond rounding error) makes the
        // comparison match what actually happened in storage instead of an
        // artifact of when a value happened to be captured.
        OffsetDateTime serverChangedAt = wo.getUpdatedAt().atOffset(ZoneOffset.UTC).truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
        OffsetDateTime baseUpdatedAt = change.baseUpdatedAt() != null
                ? change.baseUpdatedAt().truncatedTo(java.time.temporal.ChronoUnit.MILLIS) : null;
        boolean serverChangedSinceClientSnapshot = baseUpdatedAt != null && serverChangedAt.isAfter(baseUpdatedAt);

        if (!serverChangedSinceClientSnapshot) {
            // No concurrent server-side edit - apply the offline change directly.
            applyStatusToWorkOrder(wo, change);
            workOrderRepository.save(wo);
            return recordApplied(change, deviceId, "WORK_ORDER_STATUS", wo.getId(), "APPLIED",
                    "Applied with no conflict.");
        }

        // Genuine conflict: both sides touched this work order's status while
        // the technician was offline. Field-level last-write-wins by wall clock.
        String serverValue = wo.getStatus();
        String clientValue = change.newStatus();
        boolean clientWins = change.clientChangedAt().truncatedTo(java.time.temporal.ChronoUnit.MILLIS).isAfter(serverChangedAt);

        SyncConflict conflict = new SyncConflict();
        conflict.setWorkOrder(wo);
        conflict.setFieldName("status");
        conflict.setClientValue(clientValue);
        conflict.setServerValue(serverValue);
        conflict.setWinningSide(clientWins ? "CLIENT" : "SERVER");
        conflict.setClientChangedAt(change.clientChangedAt());
        conflict.setServerChangedAt(serverChangedAt);
        conflict.setDeviceId(deviceId);
        conflict.setIdempotencyKey(change.idempotencyKey());
        conflictRepository.save(conflict);

        auditService.record("WorkOrder", wo.getId(), AuditAction.SYNC_CONFLICT_DETECTED,
                serverValue, clientValue + " (winner=" + conflict.getWinningSide() + ")");

        String result;
        String message;
        if (clientWins) {
            applyStatusToWorkOrder(wo, change);
            workOrderRepository.save(wo);
            result = "CONFLICT_CLIENT_WON";
            message = "Server was also edited while offline (server value: '" + serverValue
                    + "'), but the offline edit was later (" + change.clientChangedAt() + " > " + serverChangedAt
                    + ") and won. Server's concurrent value discarded but logged in sync_conflicts.";
        } else {
            // Server value stands; the client's conflicting value is intentionally
            // NOT applied, but is fully preserved in the sync_conflicts row above -
            // nothing is silently lost, it just isn't the value that took effect.
            result = "CONFLICT_SERVER_WON";
            message = "Server was also edited while offline and that edit was later (" + serverChangedAt + " >= "
                    + change.clientChangedAt() + "). The offline status change ('" + clientValue
                    + "') was discarded but logged in sync_conflicts for manual review.";
        }
        return recordApplied(change, deviceId, "WORK_ORDER_STATUS", wo.getId(), result, message);
    }

    private void applyStatusToWorkOrder(WorkOrder wo, SyncChangeDto change) {
        if (change.newStatus() != null) {
            wo.setStatus(change.newStatus());
        }
        if ("COMPLETED".equalsIgnoreCase(change.newStatus())) {
            wo.setCompletionNotes(change.completionNotes());
            wo.setCompletedAt(LocalDateTime.now(ZoneOffset.UTC));
        }
    }

    private SyncChangeResult applyMaterialChange(SyncChangeDto change, String deviceId, Long technicianUserId) {
        WorkOrder wo = workOrderRepository.findById(change.workOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found: " + change.workOrderId()));

        WorkOrderMaterial material = new WorkOrderMaterial();
        material.setWorkOrder(wo);
        material.setItemDescription(change.itemDescription());
        material.setQuantity(change.quantity());
        material.setUnitCost(change.unitCost() != null ? change.unitCost() : BigDecimal.ZERO);
        material.setSource("MOBILE");
        material.setIdempotencyKey(change.idempotencyKey());
        materialRepository.save(material);

        return recordApplied(change, deviceId, "WORK_ORDER_MATERIAL", material.getId(), "APPLIED",
                "Material appended (additive, no conflict possible).");
    }

    private SyncChangeResult applyResourceChange(SyncChangeDto change, String deviceId) {
        WorkOrder wo = workOrderRepository.findById(change.workOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found: " + change.workOrderId()));
        User technician = userRepository.findById(change.technicianId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + change.technicianId()));

        WorkOrderResource resource = new WorkOrderResource();
        resource.setWorkOrder(wo);
        resource.setTechnician(technician);
        resource.setLaborHours(change.laborHours());
        resource.setHourlyRate(change.hourlyRate() != null ? change.hourlyRate() : BigDecimal.ZERO);
        resource.setWorkDate(change.workDate());
        resource.setSource("MOBILE");
        resource.setIdempotencyKey(change.idempotencyKey());
        resourceRepository.save(resource);

        return recordApplied(change, deviceId, "WORK_ORDER_RESOURCE", resource.getId(), "APPLIED",
                "Labor appended (additive, no conflict possible).");
    }

    private SyncChangeResult applyMeterReadingChange(SyncChangeDto change, String deviceId, Long technicianUserId) {
        var response = meterReadingService.recordReading(
                change.assetMeterId(),
                new MeterReadingRequest(change.readingValue(), change.idempotencyKey()),
                technicianUserId,
                "MOBILE");
        // MeterReadingService itself performs the idempotency check and PM-trigger
        // evaluation; we still write our own ledger row below so this batch's
        // idempotency accounting stays consistent with every other change type.
        return recordApplied(change, deviceId, "METER_READING", response.id(), "APPLIED",
                "Meter reading recorded" + (response.generatedWorkOrderId() != null
                        ? "; triggered PM work order #" + response.generatedWorkOrderId() : "."));
    }

    private SyncChangeResult recordApplied(SyncChangeDto change, String deviceId, String entityType, Long entityId,
                                            String result, String message) {
        SyncAppliedChange ledger = new SyncAppliedChange();
        ledger.setIdempotencyKey(change.idempotencyKey());
        ledger.setDeviceId(deviceId != null ? deviceId : "n/a");
        ledger.setClientSeq(change.clientSeq());
        ledger.setEntityType(entityType);
        ledger.setEntityId(entityId);
        ledger.setOperation("SYNC_APPLY");
        ledger.setResult(result);
        ledgerRepository.save(ledger);

        auditService.record(entityType, entityId, AuditAction.SYNC_CHANGE_APPLIED, null, message);
        return new SyncChangeResult(change.idempotencyKey(), result, message, entityId);
    }
}
