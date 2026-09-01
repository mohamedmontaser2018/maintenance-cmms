-- Work requests -> work orders -> operations / materials / resources, plus
-- failure events, meter readings, and maintenance costs.

CREATE TABLE work_requests (
    id              BIGSERIAL PRIMARY KEY,
    asset_id        BIGINT NOT NULL REFERENCES assets(id),
    requested_by    BIGINT REFERENCES users(id),
    description     VARCHAR(2000) NOT NULL,
    priority        VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    version         BIGINT NOT NULL DEFAULT 0
);

-- status lifecycle: OPEN -> ASSIGNED -> IN_PROGRESS -> COMPLETED
--                                              \-> ON_HOLD -> IN_PROGRESS
--                    OPEN/ASSIGNED -> CANCELLED
-- `status` and `priority`/`assigned_to`/`scheduled_date` are the fields a web
-- dispatcher and an offline mobile technician can both independently change -
-- see SyncService for the field-level last-write-wins conflict policy that
-- governs this table specifically.
CREATE TABLE work_orders (
    id                  BIGSERIAL PRIMARY KEY,
    wo_number           VARCHAR(50) NOT NULL UNIQUE,
    work_request_id     BIGINT REFERENCES work_requests(id),
    schedule_id         BIGINT REFERENCES maintenance_schedules(id),
    asset_id            BIGINT NOT NULL REFERENCES assets(id),
    type                VARCHAR(20) NOT NULL DEFAULT 'CORRECTIVE' CHECK (type IN ('CORRECTIVE','PREVENTIVE','INSPECTION')),
    priority             VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    assigned_to          BIGINT REFERENCES users(id),
    scheduled_date        DATE,
    due_date              DATE,
    description           VARCHAR(2000),
    completion_notes      VARCHAR(2000),
    completed_at          TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_wo_asset ON work_orders(asset_id);
CREATE INDEX idx_wo_assigned_to ON work_orders(assigned_to);
CREATE INDEX idx_wo_schedule ON work_orders(schedule_id);

CREATE TABLE work_order_operations (
    id              BIGSERIAL PRIMARY KEY,
    work_order_id   BIGINT NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    sequence_no     INT NOT NULL DEFAULT 0,
    description     VARCHAR(1000) NOT NULL,
    estimated_hours NUMERIC(9,2) NOT NULL DEFAULT 0,
    actual_hours    NUMERIC(9,2) NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    version         BIGINT NOT NULL DEFAULT 0
);

-- Materials, labor resources, and meter readings are append-only records a
-- technician can create while offline. Each carries a client-generated
-- idempotency_key (UUID) so the sync endpoint can apply a replayed queued
-- change exactly once (INSERT ... ON CONFLICT (idempotency_key) DO NOTHING /
-- unique-violation-is-a-no-op, mirrored by sync_applied_changes as the
-- authoritative idempotency ledger). `source` distinguishes a row created
-- directly via the web API (idempotency_key NULL, not sync-relevant) from one
-- synced up from a mobile device.
CREATE TABLE work_order_materials (
    id              BIGSERIAL PRIMARY KEY,
    work_order_id   BIGINT NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    item_description VARCHAR(500) NOT NULL,
    quantity        NUMERIC(12,2) NOT NULL,
    unit_cost       NUMERIC(12,2) NOT NULL DEFAULT 0,
    source          VARCHAR(20) NOT NULL DEFAULT 'WEB' CHECK (source IN ('WEB','MOBILE')),
    idempotency_key UUID UNIQUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE work_order_resources (
    id              BIGSERIAL PRIMARY KEY,
    work_order_id   BIGINT NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    technician_id   BIGINT NOT NULL REFERENCES users(id),
    labor_hours     NUMERIC(9,2) NOT NULL,
    hourly_rate     NUMERIC(9,2) NOT NULL DEFAULT 0,
    work_date       DATE NOT NULL,
    source          VARCHAR(20) NOT NULL DEFAULT 'WEB' CHECK (source IN ('WEB','MOBILE')),
    idempotency_key UUID UNIQUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE failure_events (
    id              BIGSERIAL PRIMARY KEY,
    work_order_id   BIGINT NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    failure_code_id BIGINT NOT NULL REFERENCES failure_codes(id),
    reported_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    description     VARCHAR(1000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

-- Recording a reading here is the trigger point for usage-based PM
-- generation - see MeterReadingService.recordReading().
CREATE TABLE meter_readings (
    id              BIGSERIAL PRIMARY KEY,
    asset_meter_id  BIGINT NOT NULL REFERENCES asset_meters(id) ON DELETE CASCADE,
    reading_value   NUMERIC(14,2) NOT NULL,
    reading_date    TIMESTAMPTZ NOT NULL DEFAULT now(),
    recorded_by     BIGINT REFERENCES users(id),
    source          VARCHAR(20) NOT NULL DEFAULT 'WEB' CHECK (source IN ('WEB','MOBILE')),
    idempotency_key UUID UNIQUE,
    generated_work_order_id BIGINT REFERENCES work_orders(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_meter_readings_meter ON meter_readings(asset_meter_id, reading_date);

CREATE TABLE maintenance_costs (
    id              BIGSERIAL PRIMARY KEY,
    work_order_id   BIGINT NOT NULL REFERENCES work_orders(id) ON DELETE CASCADE,
    cost_type       VARCHAR(20) NOT NULL CHECK (cost_type IN ('LABOR','MATERIAL','OTHER')),
    amount          NUMERIC(12,2) NOT NULL,
    incurred_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_costs_work_order ON maintenance_costs(work_order_id);
