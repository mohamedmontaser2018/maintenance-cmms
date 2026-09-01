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
import java.util.UUID;

/** Labor recorded against a work order. Append-only, offline-capable - see WorkOrderMaterial. */
@Entity
@Table(name = "work_order_resources")
@Getter
@Setter
@NoArgsConstructor
public class WorkOrderResource extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "technician_id", nullable = false)
    private User technician;

    @Column(name = "labor_hours", nullable = false, precision = 9, scale = 2)
    private BigDecimal laborHours;

    @Column(name = "hourly_rate", nullable = false, precision = 9, scale = 2)
    private BigDecimal hourlyRate = BigDecimal.ZERO;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    @Column(nullable = false, length = 20)
    private String source = "WEB";

    @Column(name = "idempotency_key", unique = true)
    private UUID idempotencyKey;
}
