-- Sync idempotency ledger and conflict log.
--
-- sync_applied_changes is the authoritative record of every queued change a
-- mobile device has ever pushed. Its UNIQUE(idempotency_key) constraint is
-- what makes SyncService.applyChange() safe to retry: a client that dropped
-- connection mid-request and resubmits the same queued change (same
-- client-generated UUID) hits a unique violation / pre-check hit on
-- idempotency_key and the change is treated as already-applied rather than
-- applied a second time. This is the same idempotency-key-unique-constraint
-- pattern used for RabbitMQ consumer dedup elsewhere in this portfolio.
CREATE TABLE sync_applied_changes (
    id              BIGSERIAL PRIMARY KEY,
    idempotency_key UUID NOT NULL UNIQUE,
    device_id       VARCHAR(100) NOT NULL,
    client_seq      BIGINT NOT NULL,
    entity_type     VARCHAR(50) NOT NULL,
    entity_id       BIGINT,
    operation       VARCHAR(30) NOT NULL,
    result          VARCHAR(20) NOT NULL DEFAULT 'APPLIED' CHECK (result IN ('APPLIED','CONFLICT_CLIENT_WON','CONFLICT_SERVER_WON')),
    applied_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_sync_applied_device ON sync_applied_changes(device_id, client_seq);

-- One row per detected field-level conflict between an offline mobile edit
-- and a concurrent server-side (web) edit to the same work order field.
-- Written regardless of which side wins, so a conflict is always visible for
-- manual review even though the losing value is not applied - see
-- SyncService's documented last-write-wins policy.
CREATE TABLE sync_conflicts (
    id                  BIGSERIAL PRIMARY KEY,
    work_order_id       BIGINT NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    field_name          VARCHAR(100) NOT NULL,
    client_value        VARCHAR(500),
    server_value        VARCHAR(500),
    winning_side        VARCHAR(10) NOT NULL CHECK (winning_side IN ('CLIENT','SERVER')),
    client_changed_at   TIMESTAMPTZ NOT NULL,
    server_changed_at   TIMESTAMPTZ NOT NULL,
    device_id           VARCHAR(100) NOT NULL,
    idempotency_key      UUID NOT NULL,
    detected_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    reviewed             BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_sync_conflicts_wo ON sync_conflicts(work_order_id);
