package com.cmms.service;

import com.cmms.AbstractIntegrationTest;
import com.cmms.dto.asset.AssetResponse;
import com.cmms.dto.sync.SyncChangeDto;
import com.cmms.dto.sync.SyncPushRequest;
import com.cmms.dto.sync.SyncPushResponse;
import com.cmms.dto.workorder.WorkOrderResponse;
import com.cmms.dto.workorder.WorkOrderUpdateRequest;
import com.cmms.entity.SyncConflict;
import com.cmms.entity.WorkOrder;
import com.cmms.repository.SyncConflictRepository;
import com.cmms.repository.WorkOrderRepository;
import com.cmms.security.AppUserDetailsService;
import com.cmms.security.AppUserPrincipal;
import com.cmms.support.TestAuth;
import com.cmms.support.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Centerpiece #1's conflict scenario: the SAME work order is modified both
 * offline (by a technician on mobile) and server-side (by a dispatcher on
 * the web) while the technician has no connectivity. Verifies the documented
 * field-level last-write-wins policy in SyncService: the LATER of
 * (technician's on-device edit timestamp) vs. (the work order's updated_at
 * when the dispatcher's edit was persisted) wins, and - critically - the
 * losing value is never silently dropped: it is always recorded in
 * sync_conflicts.
 */
class SyncConflictResolutionTest extends AbstractIntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;
    @Autowired
    private WorkOrderService workOrderService;
    @Autowired
    private SyncService syncService;
    @Autowired
    private WorkOrderRepository workOrderRepository;
    @Autowired
    private SyncConflictRepository conflictRepository;
    @Autowired
    private AppUserDetailsService userDetailsService;
    @Autowired
    private TestAuth testAuth;

    @AfterEach
    void clearAuth() {
        testAuth.clear();
    }

    @Test
    void offlineEditLaterThanServerEdit_clientWins_andServerValueIsLoggedNotLost() {
        AssetResponse asset = testDataFactory.createAsset();
        WorkOrderResponse created = testDataFactory.createWorkOrder(asset.id());
        OffsetDateTime baseUpdatedAt = created.updatedAt();

        // Dispatcher edits the work order server-side WHILE the technician is offline.
        testAuth.loginAs("dispatcher1");
        workOrderService.updateWorkOrder(created.id(), new WorkOrderUpdateRequest("ON_HOLD", null, null, null));
        testAuth.clear();

        WorkOrder afterServerEdit = workOrderRepository.findById(created.id()).orElseThrow();
        OffsetDateTime serverChangedAt = afterServerEdit.getUpdatedAt().atOffset(ZoneOffset.UTC);
        assertThat(afterServerEdit.getStatus()).isEqualTo("ON_HOLD");

        // The technician's offline edit is timestamped WELL AFTER the dispatcher's
        // edit (their on-device clock recorded it later), even though it is only
        // being synced up now, after connectivity returns.
        OffsetDateTime clientChangedAt = OffsetDateTime.now().plusMinutes(5);

        AppUserPrincipal tech = (AppUserPrincipal) userDetailsService.loadUserByUsername("tech1");
        SyncChangeDto statusChange = new SyncChangeDto(
                UUID.randomUUID(), 1, "WORK_ORDER_STATUS", clientChangedAt,
                created.id(), "COMPLETED", "Fixed in the field while offline", baseUpdatedAt,
                null, null, null, null, null, null, null, null, null);
        SyncPushResponse response = syncService.push(new SyncPushRequest("device-client-wins", List.of(statusChange)), tech.getUserId());

        assertThat(response.results().get(0).result()).isEqualTo("CONFLICT_CLIENT_WON");

        WorkOrder finalState = workOrderRepository.findById(created.id()).orElseThrow();
        assertThat(finalState.getStatus()).as("client's later edit must win").isEqualTo("COMPLETED");
        assertThat(finalState.getCompletionNotes()).isEqualTo("Fixed in the field while offline");

        List<SyncConflict> conflicts = conflictRepository.findByWorkOrderId(created.id());
        assertThat(conflicts).hasSize(1);
        SyncConflict conflict = conflicts.get(0);
        assertThat(conflict.getWinningSide()).isEqualTo("CLIENT");
        assertThat(conflict.getClientValue()).isEqualTo("COMPLETED");
        assertThat(conflict.getServerValue()).as("the discarded server value must still be recorded, never silently lost")
                .isEqualTo("ON_HOLD");
    }

    @Test
    void offlineEditEarlierThanServerEdit_serverWins_andClientValueIsLoggedNotLost() {
        AssetResponse asset = testDataFactory.createAsset();
        WorkOrderResponse created = testDataFactory.createWorkOrder(asset.id());
        OffsetDateTime baseUpdatedAt = created.updatedAt();

        // The technician's offline edit happened BEFORE the dispatcher's server-side
        // edit (well before the snapshot the client cached, even) - clearly earlier.
        OffsetDateTime clientChangedAt = baseUpdatedAt.minusMinutes(5);

        testAuth.loginAs("dispatcher1");
        workOrderService.updateWorkOrder(created.id(), new WorkOrderUpdateRequest("CANCELLED", null, null, null));
        testAuth.clear();

        AppUserPrincipal tech = (AppUserPrincipal) userDetailsService.loadUserByUsername("tech1");
        SyncChangeDto statusChange = new SyncChangeDto(
                UUID.randomUUID(), 1, "WORK_ORDER_STATUS", clientChangedAt,
                created.id(), "COMPLETED", "Fixed in the field while offline", baseUpdatedAt,
                null, null, null, null, null, null, null, null, null);
        SyncPushResponse response = syncService.push(new SyncPushRequest("device-server-wins", List.of(statusChange)), tech.getUserId());

        assertThat(response.results().get(0).result()).isEqualTo("CONFLICT_SERVER_WON");

        WorkOrder finalState = workOrderRepository.findById(created.id()).orElseThrow();
        assertThat(finalState.getStatus()).as("server's later edit must win; offline edit must NOT overwrite it")
                .isEqualTo("CANCELLED");

        List<SyncConflict> conflicts = conflictRepository.findByWorkOrderId(created.id());
        assertThat(conflicts).hasSize(1);
        SyncConflict conflict = conflicts.get(0);
        assertThat(conflict.getWinningSide()).isEqualTo("SERVER");
        assertThat(conflict.getServerValue()).isEqualTo("CANCELLED");
        assertThat(conflict.getClientValue()).as("the discarded client value must still be recorded, never silently lost")
                .isEqualTo("COMPLETED");
    }

    @Test
    void offlineEditWithNoServerChangeSinceSnapshot_appliesCleanlyWithNoConflict() {
        AssetResponse asset = testDataFactory.createAsset();
        WorkOrderResponse created = testDataFactory.createWorkOrder(asset.id());
        OffsetDateTime baseUpdatedAt = created.updatedAt();

        AppUserPrincipal tech = (AppUserPrincipal) userDetailsService.loadUserByUsername("tech1");
        SyncChangeDto statusChange = new SyncChangeDto(
                UUID.randomUUID(), 1, "WORK_ORDER_STATUS", OffsetDateTime.now(),
                created.id(), "IN_PROGRESS", null, baseUpdatedAt,
                null, null, null, null, null, null, null, null, null);
        SyncPushResponse response = syncService.push(new SyncPushRequest("device-no-conflict", List.of(statusChange)), tech.getUserId());

        assertThat(response.results().get(0).result()).isEqualTo("APPLIED");
        assertThat(conflictRepository.findByWorkOrderId(created.id())).isEmpty();

        WorkOrder finalState = workOrderRepository.findById(created.id()).orElseThrow();
        assertThat(finalState.getStatus()).isEqualTo("IN_PROGRESS");
    }
}
