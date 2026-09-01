package com.cmms.support;

import com.cmms.dto.asset.AssetCategoryRequest;
import com.cmms.dto.asset.AssetLocationRequest;
import com.cmms.dto.asset.AssetMeterRequest;
import com.cmms.dto.asset.AssetMeterResponse;
import com.cmms.dto.asset.AssetRequest;
import com.cmms.dto.asset.AssetResponse;
import com.cmms.dto.program.MaintenanceProgramRequest;
import com.cmms.dto.program.MaintenanceScheduleRequest;
import com.cmms.dto.program.MaintenanceScheduleResponse;
import com.cmms.dto.workorder.WorkOrderRequest;
import com.cmms.dto.workorder.WorkOrderResponse;
import com.cmms.service.AssetService;
import com.cmms.service.MaintenanceProgramService;
import com.cmms.service.WorkOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/** Builds real reference/domain data via the actual services (not raw repository
 *  inserts), so every test exercises the same code path production traffic does. */
@Component
public class TestDataFactory {

    @Autowired
    private AssetService assetService;
    @Autowired
    private MaintenanceProgramService programService;
    @Autowired
    private WorkOrderService workOrderService;
    @Autowired
    private TestAuth testAuth;

    /** Runs data setup as "admin" in its own committed transaction, regardless of
     *  whatever auth context (or none) the calling test thread currently has. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AssetResponse createAsset() {
        testAuth.loginAs("admin");
        try {
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            var category = assetService.createCategory(new AssetCategoryRequest("Category-" + suffix, "Test category"));
            var location = assetService.createLocation(new AssetLocationRequest("LOC-" + suffix, "Location " + suffix, null));
            return assetService.createAsset(new AssetRequest(
                    "TAG-" + suffix, "Asset " + suffix, category.id(), location.id(),
                    "MEDIUM", "Acme", "M-100", "SN-" + suffix, null));
        } finally {
            testAuth.clear();
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AssetMeterResponse createMeter(Long assetId) {
        testAuth.loginAs("admin");
        try {
            return assetService.createMeter(assetId, new AssetMeterRequest("Running Hours", "HOURS", "CUMULATIVE"));
        } finally {
            testAuth.clear();
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public MaintenanceScheduleResponse createMeterSchedule(Long assetId, Long meterId, BigDecimal thresholdValue) {
        testAuth.loginAs("admin");
        try {
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            var program = programService.createProgram(new MaintenanceProgramRequest("Program-" + suffix, "Usage-based PM", null));
            return programService.createSchedule(new MaintenanceScheduleRequest(
                    program.id(), assetId, "Schedule-" + suffix, "METER", null, null,
                    meterId, thresholdValue, "Auto-generated PM from meter threshold"));
        } finally {
            testAuth.clear();
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public WorkOrderResponse createWorkOrder(Long assetId) {
        testAuth.loginAs("admin");
        try {
            return workOrderService.createWorkOrder(new WorkOrderRequest(
                    assetId, null, "CORRECTIVE", "MEDIUM", null, null, null, "Test work order"));
        } finally {
            testAuth.clear();
        }
    }
}
