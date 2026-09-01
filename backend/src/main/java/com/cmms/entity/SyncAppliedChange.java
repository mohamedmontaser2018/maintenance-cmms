package com.cmms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Authoritative idempotency ledger for every queued change pushed by a
 * mobile device. UNIQUE(idempotency_key) is what makes SyncService.applyChange()
 * safe to retry after a dropped connection: replaying the same
 * client-generated UUID is detected here and treated as already-applied
 * rather than applied a second time.
 */
@Entity
@Table(name = "sync_applied_changes")
@Getter
@Setter
@NoArgsConstructor
public class SyncAppliedChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private UUID idempotencyKey;

    @Column(name = "device_id", nullable = false, length = 100)
    private String deviceId;

    @Column(name = "client_seq", nullable = false)
    private Long clientSeq;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(nullable = false, length = 30)
    private String operation;

    @Column(nullable = false, length = 20)
    private String result = "APPLIED";

    @Column(name = "applied_at", nullable = false)
    private OffsetDateTime appliedAt = OffsetDateTime.now();
}
