package com.cmms.service;

import com.cmms.audit.AuditAction;
import com.cmms.audit.AuditService;
import com.cmms.dto.program.MaintenanceProgramRequest;
import com.cmms.dto.program.MaintenanceProgramResponse;
import com.cmms.dto.program.MaintenanceScheduleRequest;
import com.cmms.dto.program.MaintenanceScheduleResponse;
import com.cmms.entity.Asset;
import com.cmms.entity.AssetMeter;
import com.cmms.entity.MaintenanceProgram;
import com.cmms.entity.MaintenanceSchedule;
import com.cmms.exception.ResourceNotFoundException;
import com.cmms.mapper.MaintenanceProgramMapper;
import com.cmms.repository.AssetCategoryRepository;
import com.cmms.repository.AssetMeterRepository;
import com.cmms.repository.AssetRepository;
import com.cmms.repository.MaintenanceProgramRepository;
import com.cmms.repository.MaintenanceScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MaintenanceProgramService {

    private final MaintenanceProgramRepository programRepository;
    private final MaintenanceScheduleRepository scheduleRepository;
    private final AssetCategoryRepository categoryRepository;
    private final AssetRepository assetRepository;
    private final AssetMeterRepository meterRepository;
    private final MaintenanceProgramMapper mapper;
    private final AuditService auditService;

    @Transactional
    public MaintenanceProgramResponse createProgram(MaintenanceProgramRequest request) {
        MaintenanceProgram program = new MaintenanceProgram();
        program.setName(request.name());
        program.setDescription(request.description());
        if (request.assetCategoryId() != null) {
            program.setAssetCategory(categoryRepository.findById(request.assetCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.assetCategoryId())));
        }
        programRepository.save(program);
        return mapper.toResponse(program);
    }

    @Transactional(readOnly = true)
    public List<MaintenanceProgramResponse> listPrograms() {
        return programRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public MaintenanceScheduleResponse createSchedule(MaintenanceScheduleRequest request) {
        MaintenanceProgram program = programRepository.findById(request.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Program not found: " + request.programId()));
        Asset asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + request.assetId()));

        MaintenanceSchedule schedule = new MaintenanceSchedule();
        schedule.setProgram(program);
        schedule.setAsset(asset);
        schedule.setName(request.name());
        schedule.setTriggerType(request.triggerType());
        schedule.setWorkOrderNotes(request.workOrderNotes());

        if ("METER".equalsIgnoreCase(request.triggerType())) {
            if (request.meterId() == null || request.meterThresholdValue() == null) {
                throw new IllegalArgumentException("meterId and meterThresholdValue are required for a METER-triggered schedule");
            }
            AssetMeter meter = meterRepository.findById(request.meterId())
                    .orElseThrow(() -> new ResourceNotFoundException("Meter not found: " + request.meterId()));
            schedule.setMeter(meter);
            schedule.setMeterThresholdValue(request.meterThresholdValue());
            // Baseline starts at the meter's current reading so the schedule only
            // fires once the meter has advanced by the threshold FROM NOW, not
            // from zero.
            schedule.setLastTriggeredAtReading(meter.getCurrentReading());
        } else {
            if (request.calendarIntervalDays() == null) {
                throw new IllegalArgumentException("calendarIntervalDays is required for a CALENDAR-triggered schedule");
            }
            schedule.setCalendarIntervalDays(request.calendarIntervalDays());
            schedule.setNextDueDate(request.nextDueDate());
        }

        scheduleRepository.save(schedule);
        auditService.record("MaintenanceSchedule", schedule.getId(), AuditAction.SCHEDULE_CREATED, null, request);
        return mapper.toResponse(schedule);
    }

    @Transactional(readOnly = true)
    public List<MaintenanceScheduleResponse> listSchedules() {
        return scheduleRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MaintenanceScheduleResponse getSchedule(Long id) {
        return mapper.toResponse(scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + id)));
    }
}
