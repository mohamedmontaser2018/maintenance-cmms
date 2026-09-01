package com.cmms.controller;

import com.cmms.dto.workorder.MaterialRequest;
import com.cmms.dto.workorder.MaterialResponse;
import com.cmms.dto.workorder.ResourceRequest;
import com.cmms.dto.workorder.ResourceResponse;
import com.cmms.dto.workorder.WorkOrderCompleteRequest;
import com.cmms.dto.workorder.WorkOrderRequest;
import com.cmms.dto.workorder.WorkOrderResponse;
import com.cmms.dto.workorder.WorkOrderUpdateRequest;
import com.cmms.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    @PostMapping
    @PreAuthorize("hasAuthority('WORK_ORDER_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkOrderResponse create(@Valid @RequestBody WorkOrderRequest request) {
        return workOrderService.createWorkOrder(request);
    }

    @GetMapping
    public List<WorkOrderResponse> list(@RequestParam(required = false) String status,
                                         @RequestParam(required = false) Long assignedTo,
                                         @RequestParam(required = false) Long assetId) {
        if (status == null && assignedTo == null && assetId == null) {
            return workOrderService.listWorkOrders();
        }
        return workOrderService.listWorkOrders(status, assignedTo, assetId);
    }

    @GetMapping("/{id}")
    public WorkOrderResponse get(@PathVariable Long id) {
        return workOrderService.getWorkOrder(id);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('WORK_ORDER_MANAGE')")
    public WorkOrderResponse update(@PathVariable Long id, @RequestBody WorkOrderUpdateRequest request) {
        return workOrderService.updateWorkOrder(id, request);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('WORK_ORDER_EXECUTE')")
    public WorkOrderResponse complete(@PathVariable Long id, @RequestBody WorkOrderCompleteRequest request) {
        return workOrderService.completeWorkOrder(id, request);
    }

    @PostMapping("/{id}/materials")
    @PreAuthorize("hasAuthority('WORK_ORDER_EXECUTE')")
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse addMaterial(@PathVariable Long id, @Valid @RequestBody MaterialRequest request) {
        return workOrderService.addMaterial(id, request);
    }

    @GetMapping("/{id}/materials")
    public List<MaterialResponse> listMaterials(@PathVariable Long id) {
        return workOrderService.listMaterials(id);
    }

    @PostMapping("/{id}/resources")
    @PreAuthorize("hasAuthority('WORK_ORDER_EXECUTE')")
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse addResource(@PathVariable Long id, @Valid @RequestBody ResourceRequest request) {
        return workOrderService.addResource(id, request);
    }

    @GetMapping("/{id}/resources")
    public List<ResourceResponse> listResources(@PathVariable Long id) {
        return workOrderService.listResources(id);
    }
}
