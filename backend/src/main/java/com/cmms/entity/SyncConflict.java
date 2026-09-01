package com.cmms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * One row per detected field-level conflict between an offline mobile edit
 * and a concurrent server-side edit to the same work order field. Written
 * regardless of which side wins, so a conflict is always visible for manual
 * review even though the losing value was not applied.
 */
@Entity
@Table(name = "sync_conflicts")
@Getter
@Setter
@NoArgsConstructor
public class SyncConflict {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @Column(name = "field_name", nullable = false, length = 100)
    private String fieldName;

    @Column(name = "client_value", length = 500)
    private String clientValue;

    @Column(name = "server_value", length = 500)
    private String serverValue;

    @Column(name = "winning_side", nullable = false, length = 10)
    private String winningSide;

    @Column(name = "client_changed_at", nullable = false)
    private OffsetDateTime clientChangedAt;

    @Column(name = "server_changed_at", nullable = false)
    private OffsetDateTime serverChangedAt;

    @Column(name = "device_id", nullable = false, length = 100)
    private String deviceId;

    @Column(name = "idempotency_key", nullable = false)
    private UUID idempotencyKey;

    @Column(name = "detected_at", nullable = false)
    private OffsetDateTime detectedAt = OffsetDateTime.now();

    @Column(nullable = false)
    private boolean reviewed = false;
}
