-- Failure codes, maintenance programs, and maintenance schedules (calendar- or
-- meter/usage-based).

CREATE TABLE failure_codes (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50) NOT NULL UNIQUE,
    description     VARCHAR(500) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE maintenance_programs (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(255) NOT NULL,
    description         VARCHAR(1000),
    asset_category_id   BIGINT REFERENCES asset_categories(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version             BIGINT NOT NULL DEFAULT 0
);

-- trigger_type = 'CALENDAR': next_due_date advances by calendar_interval_days
-- each time a PM work order is generated for this schedule.
-- trigger_type = 'METER': a new work order is generated once the tracked
-- meter's cumulative reading has advanced by >= meter_threshold_value since
-- last_triggered_at_reading. last_triggered_at_reading is the guarded
-- baseline column used to make threshold-crossing detection concurrency-safe
-- (see MeterReadingService) - it only ever moves forward, and only one
-- concurrent transaction can win the guarded update that advances it.
CREATE TABLE maintenance_schedules (
    id                          BIGSERIAL PRIMARY KEY,
    program_id                  BIGINT NOT NULL REFERENCES maintenance_programs(id) ON DELETE CASCADE,
    asset_id                    BIGINT NOT NULL REFERENCES assets(id) ON DELETE CASCADE,
    name                        VARCHAR(255) NOT NULL,
    trigger_type                VARCHAR(20) NOT NULL DEFAULT 'CALENDAR' CHECK (trigger_type IN ('CALENDAR','METER')),
    calendar_interval_days      INT,
    next_due_date               DATE,
    meter_id                    BIGINT REFERENCES asset_meters(id),
    meter_threshold_value       NUMERIC(14,2),
    last_triggered_at_reading   NUMERIC(14,2) NOT NULL DEFAULT 0,
    last_triggered_at           TIMESTAMPTZ,
    work_order_notes            VARCHAR(1000),
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by                  VARCHAR(100),
    updated_at                  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by                  VARCHAR(100),
    status                      VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version                     BIGINT NOT NULL DEFAULT 0,
    CHECK (
        (trigger_type = 'CALENDAR' AND calendar_interval_days IS NOT NULL)
        OR
        (trigger_type = 'METER' AND meter_id IS NOT NULL AND meter_threshold_value IS NOT NULL)
    )
);

CREATE INDEX idx_schedules_asset ON maintenance_schedules(asset_id);
CREATE INDEX idx_schedules_meter ON maintenance_schedules(meter_id);
