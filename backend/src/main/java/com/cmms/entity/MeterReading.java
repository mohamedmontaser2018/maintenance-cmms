package com.cmms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/** Recording a reading here is the trigger point for usage-based PM generation
 *  - see MeterReadingService.recordReading(). */
@Entity
@Table(name = "meter_readings")
@Getter
@Setter
@NoArgsConstructor
public class MeterReading extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_meter_id", nullable = false)
    private AssetMeter assetMeter;

    @Column(name = "reading_value", nullable = false, precision = 14, scale = 2)
    private BigDecimal readingValue;

    @Column(name = "reading_date", nullable = false)
    private LocalDateTime readingDate = LocalDateTime.now(ZoneOffset.UTC);

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by")
    private User recordedBy;

    @Column(nullable = false, length = 20)
    private String source = "WEB";

    @Column(name = "idempotency_key", unique = true)
    private UUID idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "generated_work_order_id")
    private WorkOrder generatedWorkOrder;
}
