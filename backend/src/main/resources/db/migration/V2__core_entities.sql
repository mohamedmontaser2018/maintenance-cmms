-- Locations, categories, assets, and asset meters.

CREATE TABLE asset_categories (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(150) NOT NULL UNIQUE,
    description     VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE asset_locations (
    id                  BIGSERIAL PRIMARY KEY,
    code                VARCHAR(50) NOT NULL UNIQUE,
    name                VARCHAR(255) NOT NULL,
    parent_location_id  BIGINT REFERENCES asset_locations(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    status              VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE assets (
    id              BIGSERIAL PRIMARY KEY,
    asset_tag       VARCHAR(100) NOT NULL UNIQUE,
    name            VARCHAR(255) NOT NULL,
    category_id     BIGINT REFERENCES asset_categories(id),
    location_id     BIGINT REFERENCES asset_locations(id),
    criticality     VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    manufacturer    VARCHAR(255),
    model           VARCHAR(255),
    serial_number   VARCHAR(255),
    install_date    DATE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_assets_location ON assets(location_id);
CREATE INDEX idx_assets_category ON assets(category_id);

-- A meter tracked on an asset (running hours, cycles, mileage, ...). Meter
-- readings recorded against this meter drive usage-based PM scheduling.
CREATE TABLE asset_meters (
    id              BIGSERIAL PRIMARY KEY,
    asset_id        BIGINT NOT NULL REFERENCES assets(id) ON DELETE CASCADE,
    name            VARCHAR(150) NOT NULL,
    unit            VARCHAR(30) NOT NULL DEFAULT 'HOURS',
    meter_type      VARCHAR(30) NOT NULL DEFAULT 'CUMULATIVE',
    current_reading NUMERIC(14,2) NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (asset_id, name)
);
