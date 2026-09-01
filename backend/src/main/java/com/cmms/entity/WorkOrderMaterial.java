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
import java.util.UUID;

/**
 * Append-only: a technician can create this while offline. idempotencyKey is
 * the client-generated UUID that makes replaying the same queued sync change
 * safe - see sync_applied_changes / SyncService.
 */
@Entity
@Table(name = "work_order_materials")
@Getter
@Setter
@NoArgsConstructor
public class WorkOrderMaterial extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @Column(name = "item_description", nullable = false, length = 500)
    private String itemDescription;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantity;

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String source = "WEB";

    @Column(name = "idempotency_key", unique = true)
    private UUID idempotencyKey;
}
