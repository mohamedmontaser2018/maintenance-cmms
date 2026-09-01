package com.cmms.mapper;

import com.cmms.dto.workorder.MaterialResponse;
import com.cmms.dto.workorder.MeterReadingResponse;
import com.cmms.dto.workorder.ResourceResponse;
import com.cmms.dto.workorder.WorkOrderResponse;
import com.cmms.entity.MeterReading;
import com.cmms.entity.WorkOrder;
import com.cmms.entity.WorkOrderMaterial;
import com.cmms.entity.WorkOrderResource;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Component
public class WorkOrderMapper {

    public WorkOrderResponse toResponse(WorkOrder wo) {
        return new WorkOrderResponse(
                wo.getId(),
                wo.getWoNumber(),
                wo.getWorkRequest() != null ? wo.getWorkRequest().getId() : null,
                wo.getSchedule() != null ? wo.getSchedule().getId() : null,
                wo.getAsset().getId(),
                wo.getAsset().getAssetTag(),
                wo.getType(),
                wo.getPriority(),
                wo.getAssignedTo() != null ? wo.getAssignedTo().getId() : null,
                wo.getAssignedTo() != null ? wo.getAssignedTo().getUsername() : null,
                wo.getScheduledDate(),
                wo.getDueDate(),
                wo.getDescription(),
                wo.getCompletionNotes(),
                toUtcOffset(wo.getCompletedAt()),
                wo.getStatus(),
                wo.getVersion(),
                toUtcOffset(wo.getUpdatedAt()));
    }

    /** BaseEntity's LocalDateTime audit columns are guaranteed UTC (see
     *  JpaAuditingConfig's utcDateTimeProvider) - this just makes that
     *  explicit on the wire instead of leaving it implicit/ambiguous. */
    private OffsetDateTime toUtcOffset(LocalDateTime value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC);
    }

    public MaterialResponse toResponse(WorkOrderMaterial material) {
        return new MaterialResponse(
                material.getId(),
                material.getWorkOrder().getId(),
                material.getItemDescription(),
                material.getQuantity(),
                material.getUnitCost(),
                material.getSource(),
                material.getStatus());
    }

    public ResourceResponse toResponse(WorkOrderResource resource) {
        return new ResourceResponse(
                resource.getId(),
                resource.getWorkOrder().getId(),
                resource.getTechnician().getId(),
                resource.getLaborHours(),
                resource.getHourlyRate(),
                resource.getWorkDate(),
                resource.getSource(),
                resource.getStatus());
    }

    public MeterReadingResponse toResponse(MeterReading reading) {
        return new MeterReadingResponse(
                reading.getId(),
                reading.getAssetMeter().getId(),
                reading.getReadingValue(),
                reading.getReadingDate(),
                reading.getSource(),
                reading.getGeneratedWorkOrder() != null ? reading.getGeneratedWorkOrder().getId() : null);
    }
}
