package com.cmms.service;

import com.cmms.AbstractIntegrationTest;
import com.cmms.dto.asset.AssetResponse;
import com.cmms.dto.workorder.MaterialRequest;
import com.cmms.dto.workorder.MaterialResponse;
import com.cmms.dto.workorder.ResourceRequest;
import com.cmms.dto.workorder.ResourceResponse;
import com.cmms.dto.workorder.WorkOrderCompleteRequest;
import com.cmms.dto.workorder.WorkOrderResponse;
import com.cmms.dto.workorder.WorkOrderUpdateRequest;
import com.cmms.support.TestAuth;
import com.cmms.support.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end functional flow: Location -> Asset -> Work Order -> Operations
 * (materials + labor) -> Completion, exercised through the real services
 * against the real database (no mocks).
 */
class WorkOrderFlowTest extends AbstractIntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;
    @Autowired
    private WorkOrderService workOrderService;
    @Autowired
    private TestAuth testAuth;

    @AfterEach
    void clearAuth() {
        testAuth.clear();
    }

    @Test
    void createAssignMaterialLaborAndCompleteWorkOrder() {
        AssetResponse asset = testDataFactory.createAsset();
        WorkOrderResponse wo = testDataFactory.createWorkOrder(asset.id());
        assertThat(wo.status()).isEqualTo("OPEN");
        assertThat(wo.assetId()).isEqualTo(asset.id());

        testAuth.loginAs("dispatcher1");
        WorkOrderResponse assigned = workOrderService.updateWorkOrder(wo.id(),
                new WorkOrderUpdateRequest("ASSIGNED", "HIGH", null, LocalDate.now()));
        assertThat(assigned.status()).isEqualTo("ASSIGNED");
        assertThat(assigned.priority()).isEqualTo("HIGH");
        testAuth.clear();

        testAuth.loginAs("tech1");
        MaterialResponse material = workOrderService.addMaterial(wo.id(),
                new MaterialRequest("Replacement bearing", new BigDecimal("2"), new BigDecimal("45.00")));
        assertThat(material.source()).isEqualTo("WEB");

        ResourceResponse resource = workOrderService.addResource(wo.id(),
                new ResourceRequest(currentTechId(), new BigDecimal("3.5"), new BigDecimal("60.00"), LocalDate.now()));
        assertThat(resource.laborHours()).isEqualByComparingTo("3.5");

        WorkOrderResponse completed = workOrderService.completeWorkOrder(wo.id(),
                new WorkOrderCompleteRequest("Bearing replaced, tested OK."));
        assertThat(completed.status()).isEqualTo("COMPLETED");
        assertThat(completed.completionNotes()).isEqualTo("Bearing replaced, tested OK.");
        assertThat(completed.completedAt()).isNotNull();

        assertThat(workOrderService.listMaterials(wo.id())).hasSize(1);
        assertThat(workOrderService.listResources(wo.id())).hasSize(1);
    }

    private Long currentTechId() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return ((com.cmms.security.AppUserPrincipal) auth.getPrincipal()).getUserId();
    }
}
