package com.cmms.service;

import com.cmms.AbstractIntegrationTest;
import com.cmms.dto.asset.AssetResponse;
import com.cmms.dto.sync.SyncChangeDto;
import com.cmms.dto.sync.SyncPushRequest;
import com.cmms.dto.sync.SyncPushResponse;
import com.cmms.dto.workorder.WorkOrderResponse;
import com.cmms.repository.WorkOrderMaterialRepository;
import com.cmms.security.AppUserDetailsService;
import com.cmms.security.AppUserPrincipal;
import com.cmms.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Same queued change submitted twice (simulating a sync retry after a
 * dropped connection: the client never received the first response, so it
 * resubmits the exact same batch, same idempotencyKey) must be applied
 * exactly once.
 */
class SyncIdempotencyTest extends AbstractIntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;
    @Autowired
    private SyncService syncService;
    @Autowired
    private WorkOrderMaterialRepository materialRepository;
    @Autowired
    private AppUserDetailsService userDetailsService;

    @Test
    void resubmittingSameQueuedChange_isAppliedExactlyOnce() {
        AssetResponse asset = testDataFactory.createAsset();
        WorkOrderResponse wo = testDataFactory.createWorkOrder(asset.id());
        AppUserPrincipal tech = (AppUserPrincipal) userDetailsService.loadUserByUsername("tech1");

        UUID idempotencyKey = UUID.randomUUID();
        SyncChangeDto materialChange = new SyncChangeDto(
                idempotencyKey, 1, "WORK_ORDER_MATERIAL", OffsetDateTime.now(),
                wo.id(), null, null, null,
                "Replacement filter", new BigDecimal("2"), new BigDecimal("15.50"),
                null, null, null, null,
                null, null);
        SyncPushRequest request = new SyncPushRequest("device-idem-test", List.of(materialChange));

        SyncPushResponse first = syncService.push(request, tech.getUserId());
        assertThat(first.results()).hasSize(1);
        assertThat(first.results().get(0).result()).isEqualTo("APPLIED");

        // Simulate the client never receiving the response and retrying the
        // IDENTICAL batch (same idempotencyKey) after reconnecting.
        SyncPushResponse retry = syncService.push(request, tech.getUserId());
        assertThat(retry.results()).hasSize(1);
        assertThat(retry.results().get(0).result()).isEqualTo("ALREADY_APPLIED");

        // A second, differently-keyed retry to be thorough: three total pushes,
        // two with the SAME key.
        SyncPushResponse retryAgain = syncService.push(request, tech.getUserId());
        assertThat(retryAgain.results().get(0).result()).isEqualTo("ALREADY_APPLIED");

        List<?> materials = materialRepository.findByWorkOrderId(wo.id());
        assertThat(materials).as("the material must have been inserted exactly once despite three submissions")
                .hasSize(1);
    }
}
