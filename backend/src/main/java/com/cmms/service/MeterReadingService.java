package com.cmms.service;

import com.cmms.audit.AuditAction;
import com.cmms.audit.AuditService;
import com.cmms.dto.workorder.MeterReadingRequest;
import com.cmms.dto.workorder.MeterReadingResponse;
import com.cmms.entity.AssetMeter;
import com.cmms.entity.MaintenanceSchedule;
import com.cmms.entity.MeterReading;
import com.cmms.entity.User;
import com.cmms.entity.WorkOrder;
import com.cmms.exception.ResourceNotFoundException;
import com.cmms.mapper.WorkOrderMapper;
import com.cmms.repository.AssetMeterRepository;
import com.cmms.repository.MaintenanceScheduleRepository;
import com.cmms.repository.MeterReadingRepository;
import com.cmms.repository.UserRepository;
import com.cmms.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Centerpiece #2: meter-reading-triggered preventive maintenance.
 * <p>
 * Recording a reading atomically checks every METER-triggered schedule bound
 * to that meter and, if the reading has advanced the meter by at least the
 * schedule's threshold since the last time it fired, creates exactly one new
 * work order - even under two near-simultaneous readings that both cross the
 * threshold.
 * <p>
 * Concurrency-safety comes from {@link MaintenanceScheduleRepository#findByIdForUpdate}:
 * a SELECT ... FOR UPDATE that serializes any two transactions racing to
 * evaluate the same schedule. The first transaction to acquire the row lock
 * reads the current last_triggered_at_reading baseline, decides whether ITS
 * reading crosses the threshold, and - if so - advances the baseline and
 * creates the work order before releasing the lock. The second transaction,
 * once unblocked, re-reads the (now-advanced) baseline and makes its own
 * crossing decision against that fresh value, not the stale one it would
 * have seen without the lock. That is what guarantees at most one work order
 * per crossing: whichever reading arrives first "claims" the crossing, and
 * the baseline it leaves behind means a second reading that only reaches the
 * same crossing point no longer looks like a new crossing.
 */
@Service
@RequiredArgsConstructor
public class MeterReadingService {

    private final AssetMeterRepository meterRepository;
    private final MeterReadingRepository readingRepository;
    private final MaintenanceScheduleRepository scheduleRepository;
    private final WorkOrderRepository workOrderRepository;
    private final UserRepository userRepository;
    private final WorkOrderMapper mapper;
    private final AuditService auditService;
    private final WoNumberGenerator woNumberGenerator;

    @Transactional
    public MeterReadingResponse recordReading(Long meterId, MeterReadingRequest request, Long recordedByUserId, String source) {
        UUID key = request.idempotencyKey() != null ? request.idempotencyKey() : UUID.randomUUID();
        Optional<MeterReading> existing = readingRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            // Idempotent replay: the same reading was already recorded (and any PM
            // work order it triggered already created) - return the prior result
            // rather than double-recording or double-triggering.
            return mapper.toResponse(existing.get());
        }

        // Locked (not a plain findById): two near-simultaneous readings against
        // the SAME meter must serialize here, both to avoid a lost update on
        // current_reading and because this lock is what makes the PM-trigger
        // evaluation below race-free (see MaintenanceScheduleRepository#findByIdForUpdate).
        AssetMeter meter = meterRepository.findByIdForUpdate(meterId)
                .orElseThrow(() -> new ResourceNotFoundException("Meter not found: " + meterId));

        MeterReading reading = new MeterReading();
        reading.setAssetMeter(meter);
        reading.setReadingValue(request.readingValue());
        reading.setReadingDate(LocalDateTime.now(ZoneOffset.UTC));
        reading.setSource(source);
        reading.setIdempotencyKey(key);
        if (recordedByUserId != null) {
            User recordedBy = userRepository.findById(recordedByUserId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + recordedByUserId));
            reading.setRecordedBy(recordedBy);
        }

        if (request.readingValue().compareTo(meter.getCurrentReading()) > 0) {
            meter.setCurrentReading(request.readingValue());
            meterRepository.save(meter);
        }

        WorkOrder generatedWorkOrder = evaluateSchedulesForMeter(meterId, request.readingValue());
        if (generatedWorkOrder != null) {
            reading.setGeneratedWorkOrder(generatedWorkOrder);
        }

        readingRepository.save(reading);
        auditService.record("MeterReading", reading.getId(), AuditAction.METER_READING_RECORDED, null, request);
        return mapper.toResponse(reading);
    }

    /**
     * Evaluates every METER-triggered schedule bound to this meter under a
     * pessimistic row lock and creates at most one work order per schedule
     * whose threshold has been crossed by newReadingValue. Returns the last
     * work order created (for readings triggering a single schedule, the
     * common case, that is the only one) or null if nothing was triggered.
     */
    private WorkOrder evaluateSchedulesForMeter(Long meterId, BigDecimal newReadingValue) {
        // ID-only projection deliberately - see findIdsByMeterId javadoc for why
        // loading full entities here (before the pessimistic-locked re-fetch
        // below) would cause a stale-version collision.
        List<Long> candidateIds = scheduleRepository.findIdsByMeterId(meterId);
        WorkOrder lastGenerated = null;

        for (Long candidateId : candidateIds) {
            // Re-fetch under FOR UPDATE: this is the serialization point that
            // makes two concurrent readings crossing the same threshold produce
            // exactly one work order (see class javadoc).
            MaintenanceSchedule schedule = scheduleRepository.findByIdForUpdate(candidateId)
                    .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + candidateId));

            if (!"METER".equalsIgnoreCase(schedule.getTriggerType()) || !"ACTIVE".equalsIgnoreCase(schedule.getStatus())) {
                continue;
            }

            BigDecimal advancedSince = newReadingValue.subtract(schedule.getLastTriggeredAtReading());
            if (advancedSince.compareTo(schedule.getMeterThresholdValue()) < 0) {
                continue;
            }

            schedule.setLastTriggeredAtReading(newReadingValue);
            schedule.setLastTriggeredAt(LocalDateTime.now(ZoneOffset.UTC));
            scheduleRepository.save(schedule);

            WorkOrder wo = new WorkOrder();
            wo.setWoNumber(woNumberGenerator.next());
            wo.setSchedule(schedule);
            wo.setAsset(schedule.getAsset());
            wo.setType("PREVENTIVE");
            wo.setPriority("MEDIUM");
            wo.setDescription(schedule.getWorkOrderNotes() != null
                    ? schedule.getWorkOrderNotes()
                    : "Auto-generated PM work order: schedule '" + schedule.getName() + "' threshold crossed at reading " + newReadingValue);
            wo.setStatus("OPEN");
            workOrderRepository.save(wo);

            auditService.record("WorkOrder", wo.getId(), AuditAction.WORK_ORDER_AUTO_GENERATED, null,
                    "schedule=" + schedule.getId() + " threshold=" + schedule.getMeterThresholdValue()
                            + " triggeringReading=" + newReadingValue);

            lastGenerated = wo;
        }
        return lastGenerated;
    }

    @Transactional(readOnly = true)
    public List<MeterReadingResponse> listReadings(Long meterId) {
        return readingRepository.findByAssetMeterIdOrderByReadingDateDesc(meterId).stream().map(mapper::toResponse).toList();
    }
}
