package com.cmms.service;

import com.cmms.audit.AuditAction;
import com.cmms.audit.AuditService;
import com.cmms.dto.workorder.MaterialRequest;
import com.cmms.dto.workorder.MaterialResponse;
import com.cmms.dto.workorder.ResourceRequest;
import com.cmms.dto.workorder.ResourceResponse;
import com.cmms.dto.workorder.WorkOrderCompleteRequest;
import com.cmms.dto.workorder.WorkOrderRequest;
import com.cmms.dto.workorder.WorkOrderResponse;
import com.cmms.dto.workorder.WorkOrderUpdateRequest;
import com.cmms.entity.Asset;
import com.cmms.entity.User;
import com.cmms.entity.WorkOrder;
import com.cmms.entity.WorkOrderMaterial;
import com.cmms.entity.WorkOrderResource;
import com.cmms.exception.ResourceNotFoundException;
import com.cmms.integration.PushNotificationGateway;
import com.cmms.mapper.WorkOrderMapper;
import com.cmms.repository.AssetRepository;
import com.cmms.repository.UserRepository;
import com.cmms.repository.WorkOrderMaterialRepository;
import com.cmms.repository.WorkOrderRepository;
import com.cmms.repository.WorkOrderResourceRepository;
import com.cmms.specification.WorkOrderSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkOrderService {

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderMaterialRepository materialRepository;
    private final WorkOrderResourceRepository resourceRepository;
    private final AssetRepository assetRepository;
    private final UserRepository userRepository;
    private final WorkOrderMapper mapper;
    private final AuditService auditService;
    private final WoNumberGenerator woNumberGenerator;
    private final PushNotificationGateway pushNotificationGateway;

    @Transactional
    public WorkOrderResponse createWorkOrder(WorkOrderRequest request) {
        Asset asset = assetRepository.findById(request.assetId())
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + request.assetId()));

        WorkOrder wo = new WorkOrder();
        wo.setWoNumber(woNumberGenerator.next());
        wo.setAsset(asset);
        wo.setType(request.type() != null ? request.type() : "CORRECTIVE");
        wo.setPriority(request.priority() != null ? request.priority() : "MEDIUM");
        wo.setScheduledDate(request.scheduledDate());
        wo.setDueDate(request.dueDate());
        wo.setDescription(request.description());
        wo.setStatus("OPEN");
        if (request.assignedTo() != null) {
            wo.setAssignedTo(userRepository.findById(request.assignedTo())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.assignedTo())));
            wo.setStatus("ASSIGNED");
        }
        workOrderRepository.save(wo);
        auditService.record("WorkOrder", wo.getId(), AuditAction.WORK_ORDER_CREATED, null, request);
        if (wo.getAssignedTo() != null) {
            pushNotificationGateway.sendWorkOrderAssigned(wo.getAssignedTo().getId(), wo.getId(), wo.getWoNumber());
        }
        return mapper.toResponse(wo);
    }

    @Transactional(readOnly = true)
    public List<WorkOrderResponse> listWorkOrders() {
        return workOrderRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<WorkOrderResponse> listWorkOrders(String status, Long assignedTo, Long assetId) {
        Specification<WorkOrder> spec = Specification.allOf(
                WorkOrderSpecifications.hasStatus(status),
                WorkOrderSpecifications.assignedTo(assignedTo),
                WorkOrderSpecifications.forAsset(assetId));
        return workOrderRepository.findAll(spec).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public WorkOrderResponse getWorkOrder(Long id) {
        return mapper.toResponse(findWorkOrder(id));
    }

    WorkOrder findWorkOrder(Long id) {
        return workOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found: " + id));
    }

    /** Dispatcher (web) direct edit of the shared work order fields. */
    @Transactional
    public WorkOrderResponse updateWorkOrder(Long id, WorkOrderUpdateRequest request) {
        WorkOrder wo = findWorkOrder(id);
        String oldStatus = wo.getStatus();
        if (request.status() != null) {
            wo.setStatus(request.status());
        }
        if (request.priority() != null) {
            wo.setPriority(request.priority());
        }
        if (request.assignedTo() != null) {
            wo.setAssignedTo(userRepository.findById(request.assignedTo())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.assignedTo())));
        }
        if (request.scheduledDate() != null) {
            wo.setScheduledDate(request.scheduledDate());
        }
        workOrderRepository.save(wo);
        auditService.record("WorkOrder", wo.getId(), AuditAction.WORK_ORDER_UPDATED, oldStatus, request);
        return mapper.toResponse(wo);
    }

    @Transactional
    public WorkOrderResponse completeWorkOrder(Long id, WorkOrderCompleteRequest request) {
        WorkOrder wo = findWorkOrder(id);
        wo.setStatus("COMPLETED");
        wo.setCompletionNotes(request.completionNotes());
        wo.setCompletedAt(LocalDateTime.now(ZoneOffset.UTC));
        workOrderRepository.save(wo);
        auditService.record("WorkOrder", wo.getId(), AuditAction.WORK_ORDER_COMPLETED, null, request);
        return mapper.toResponse(wo);
    }

    @Transactional
    public MaterialResponse addMaterial(Long workOrderId, MaterialRequest request) {
        WorkOrder wo = findWorkOrder(workOrderId);
        WorkOrderMaterial material = new WorkOrderMaterial();
        material.setWorkOrder(wo);
        material.setItemDescription(request.itemDescription());
        material.setQuantity(request.quantity());
        material.setUnitCost(request.unitCost() != null ? request.unitCost() : java.math.BigDecimal.ZERO);
        material.setSource("WEB");
        materialRepository.save(material);
        return mapper.toResponse(material);
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> listMaterials(Long workOrderId) {
        return materialRepository.findByWorkOrderId(workOrderId).stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public ResourceResponse addResource(Long workOrderId, ResourceRequest request) {
        WorkOrder wo = findWorkOrder(workOrderId);
        User technician = userRepository.findById(request.technicianId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.technicianId()));
        WorkOrderResource resource = new WorkOrderResource();
        resource.setWorkOrder(wo);
        resource.setTechnician(technician);
        resource.setLaborHours(request.laborHours());
        resource.setHourlyRate(request.hourlyRate() != null ? request.hourlyRate() : java.math.BigDecimal.ZERO);
        resource.setWorkDate(request.workDate());
        resource.setSource("WEB");
        resourceRepository.save(resource);
        return mapper.toResponse(resource);
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> listResources(Long workOrderId) {
        return resourceRepository.findByWorkOrderId(workOrderId).stream().map(mapper::toResponse).toList();
    }
}
