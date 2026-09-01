package com.cmms.service;

import com.cmms.AbstractIntegrationTest;
import com.cmms.dto.asset.AssetMeterResponse;
import com.cmms.dto.asset.AssetResponse;
import com.cmms.dto.program.MaintenanceScheduleResponse;
import com.cmms.dto.workorder.MeterReadingRequest;
import com.cmms.entity.WorkOrder;
import com.cmms.repository.WorkOrderRepository;
import com.cmms.security.AppUserDetailsService;
import com.cmms.security.AppUserPrincipal;
import com.cmms.support.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * THE CENTERPIECE TEST for meter-reading-triggered preventive maintenance.
 * <p>
 * A METER-triggered schedule fires once its meter has advanced by >= 500
 * (from a baseline of 0) since it last fired. Two threads race to record a
 * reading of exactly 500 against the SAME meter at (as close to) the same
 * instant - both readings individually cross the threshold if evaluated
 * against the stale baseline, so a naive read-check-write implementation
 * would create two work orders. Exactly one work order must be created.
 */
class MeterReadingPmTriggerConcurrencyTest extends AbstractIntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;
    @Autowired
    private MeterReadingService meterReadingService;
    @Autowired
    private WorkOrderRepository workOrderRepository;
    @Autowired
    private AppUserDetailsService userDetailsService;

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void twoNearSimultaneousReadingsCrossingThreshold_createExactlyOneWorkOrder() throws Exception {
        AssetResponse asset = testDataFactory.createAsset();
        AssetMeterResponse meter = testDataFactory.createMeter(asset.id());
        MaintenanceScheduleResponse schedule = testDataFactory.createMeterSchedule(asset.id(), meter.id(), new BigDecimal("500"));

        AppUserPrincipal tech = (AppUserPrincipal) userDetailsService.loadUserByUsername("tech1");

        int threadCount = 2;
        BigDecimal crossingReading = new BigDecimal("500.00"); // == threshold, both threads submit the SAME reading value
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch goLatch = new CountDownLatch(1);
        AtomicInteger completed = new AtomicInteger();

        List<Future<?>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            futures.add(pool.submit(() -> {
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(tech, null, tech.getAuthorities()));
                try {
                    readyLatch.countDown();
                    goLatch.await(10, TimeUnit.SECONDS);
                    meterReadingService.recordReading(meter.id(),
                            new MeterReadingRequest(crossingReading, UUID.randomUUID()), tech.getUserId(), "MOBILE");
                    completed.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        readyLatch.await(20, TimeUnit.SECONDS);
        goLatch.countDown();
        for (Future<?> f : futures) {
            f.get(120, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(completed.get()).as("both readings should be recorded without error").isEqualTo(2);

        List<WorkOrder> generated = workOrderRepository.findByScheduleId(schedule.id());
        assertThat(generated).as("exactly one PM work order must be created for this threshold crossing, not zero, not two")
                .hasSize(1);
        assertThat(generated.get(0).getType()).isEqualTo("PREVENTIVE");
        assertThat(generated.get(0).getAsset().getId()).isEqualTo(asset.id());
    }
}
