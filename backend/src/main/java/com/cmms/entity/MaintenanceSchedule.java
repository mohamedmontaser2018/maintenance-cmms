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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * trigger_type = CALENDAR: next_due_date advances by calendar_interval_days
 * each time a PM work order is generated.
 * trigger_type = METER: a new work order is generated once the tracked
 * meter's cumulative reading has advanced by >= meter_threshold_value since
 * last_triggered_at_reading. last_triggered_at_reading only ever moves
 * forward, guarded by a pessimistic row lock in MeterReadingService so a
 * threshold crossing can create at most one work order even under
 * concurrent readings.
 */
@Entity
@Table(name = "maintenance_schedules")
@Getter
@Setter
@NoArgsConstructor
public class MaintenanceSchedule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id", nullable = false)
    private MaintenanceProgram program;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "trigger_type", nullable = false, length = 20)
    private String triggerType = "CALENDAR";

    @Column(name = "calendar_interval_days")
    private Integer calendarIntervalDays;

    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meter_id")
    private AssetMeter meter;

    @Column(name = "meter_threshold_value", precision = 14, scale = 2)
    private BigDecimal meterThresholdValue;

    @Column(name = "last_triggered_at_reading", nullable = false, precision = 14, scale = 2)
    private BigDecimal lastTriggeredAtReading = BigDecimal.ZERO;

    @Column(name = "last_triggered_at")
    private LocalDateTime lastTriggeredAt;

    @Column(name = "work_order_notes", length = 1000)
    private String workOrderNotes;
}
