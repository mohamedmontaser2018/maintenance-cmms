package com.cmms.mapper;

import com.cmms.dto.program.MaintenanceProgramResponse;
import com.cmms.dto.program.MaintenanceScheduleResponse;
import com.cmms.entity.MaintenanceProgram;
import com.cmms.entity.MaintenanceSchedule;
import org.springframework.stereotype.Component;

@Component
public class MaintenanceProgramMapper {

    public MaintenanceProgramResponse toResponse(MaintenanceProgram program) {
        return new MaintenanceProgramResponse(
                program.getId(),
                program.getName(),
                program.getDescription(),
                program.getAssetCategory() != null ? program.getAssetCategory().getId() : null,
                program.getStatus());
    }

    public MaintenanceScheduleResponse toResponse(MaintenanceSchedule schedule) {
        return new MaintenanceScheduleResponse(
                schedule.getId(),
                schedule.getProgram().getId(),
                schedule.getAsset().getId(),
                schedule.getName(),
                schedule.getTriggerType(),
                schedule.getCalendarIntervalDays(),
                schedule.getNextDueDate(),
                schedule.getMeter() != null ? schedule.getMeter().getId() : null,
                schedule.getMeterThresholdValue(),
                schedule.getLastTriggeredAtReading(),
                schedule.getLastTriggeredAt(),
                schedule.getStatus(),
                schedule.getVersion());
    }
}
