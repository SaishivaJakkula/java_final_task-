-- Shipment Tracking & Route Management System: initial schema (PostgreSQL)

CREATE TABLE hubs (
    id           BIGSERIAL      PRIMARY KEY,
    name         VARCHAR(100)   NOT NULL,
    hub_type     VARCHAR(10)    NOT NULL,
    city         VARCHAR(80)    NOT NULL,
    capacity_kg  NUMERIC(12, 2) NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT uk_hubs_name UNIQUE (name),
    CONSTRAINT ck_hubs_type CHECK (hub_type IN ('WAREHOUSE', 'HUB')),
    CONSTRAINT ck_hubs_capacity CHECK (capacity_kg > 0)
);

CREATE TABLE route_edges (
    id           BIGSERIAL      PRIMARY KEY,
    from_hub_id  BIGINT         NOT NULL REFERENCES hubs (id),
    to_hub_id    BIGINT         NOT NULL REFERENCES hubs (id),
    distance_km  NUMERIC(10, 2) NOT NULL,
    eta_minutes  INTEGER        NOT NULL,
    CONSTRAINT uk_route_edges_pair UNIQUE (from_hub_id, to_hub_id),
    CONSTRAINT ck_route_edges_distinct CHECK (from_hub_id <> to_hub_id),
    CONSTRAINT ck_route_edges_distance CHECK (distance_km > 0),
    CONSTRAINT ck_route_edges_eta CHECK (eta_minutes > 0)
);
CREATE INDEX idx_route_edges_to_hub ON route_edges (to_hub_id);

CREATE TABLE staff (
    id              BIGSERIAL    PRIMARY KEY,
    staff_type      VARCHAR(20)  NOT NULL,
    name            VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    phone           VARCHAR(15),
    license_number  VARCHAR(30),
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_staff_email UNIQUE (email),
    CONSTRAINT ck_staff_type CHECK (staff_type IN ('DRIVER', 'DISPATCHER', 'LOADER')),
    CONSTRAINT ck_staff_driver_license CHECK (staff_type <> 'DRIVER' OR license_number IS NOT NULL)
);

CREATE TABLE user_accounts (
    id             BIGSERIAL    PRIMARY KEY,
    email          VARCHAR(150) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    role           VARCHAR(20)  NOT NULL,
    staff_id       BIGINT       REFERENCES staff (id),
    enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_user_accounts_email UNIQUE (email),
    CONSTRAINT uk_user_accounts_staff UNIQUE (staff_id),
    CONSTRAINT ck_user_accounts_role CHECK (role IN ('ADMIN', 'DISPATCHER', 'DRIVER'))
);

CREATE TABLE vehicles (
    id                   BIGSERIAL      PRIMARY KEY,
    vehicle_type         VARCHAR(10)    NOT NULL,
    registration_number  VARCHAR(15)    NOT NULL,
    capacity_kg          NUMERIC(10, 2) NOT NULL,
    current_load_kg      NUMERIC(10, 2) NOT NULL DEFAULT 0,
    cost_per_km          NUMERIC(10, 2) NOT NULL,
    active               BOOLEAN        NOT NULL DEFAULT TRUE,
    version              BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT uk_vehicles_registration UNIQUE (registration_number),
    CONSTRAINT ck_vehicles_type CHECK (vehicle_type IN ('TRUCK', 'VAN', 'BIKE')),
    CONSTRAINT ck_vehicles_capacity CHECK (capacity_kg > 0),
    CONSTRAINT ck_vehicles_load CHECK (current_load_kg >= 0 AND current_load_kg <= capacity_kg),
    CONSTRAINT ck_vehicles_cost CHECK (cost_per_km >= 0)
);

CREATE TABLE routes (
    id                  BIGSERIAL      PRIMARY KEY,
    source_hub_id       BIGINT         NOT NULL REFERENCES hubs (id),
    destination_hub_id  BIGINT         NOT NULL REFERENCES hubs (id),
    optimized_by        VARCHAR(10)    NOT NULL,
    total_distance_km   NUMERIC(10, 2) NOT NULL,
    total_eta_minutes   INTEGER        NOT NULL,
    created_at          TIMESTAMPTZ    NOT NULL,
    CONSTRAINT ck_routes_hubs CHECK (source_hub_id <> destination_hub_id),
    CONSTRAINT ck_routes_optimized_by CHECK (optimized_by IN ('DISTANCE', 'TIME')),
    CONSTRAINT ck_routes_totals CHECK (total_distance_km > 0 AND total_eta_minutes > 0)
);
CREATE INDEX idx_routes_source_hub ON routes (source_hub_id);
CREATE INDEX idx_routes_destination_hub ON routes (destination_hub_id);

CREATE TABLE route_stops (
    id                         BIGSERIAL      PRIMARY KEY,
    route_id                   BIGINT         NOT NULL REFERENCES routes (id) ON DELETE CASCADE,
    stop_sequence              INTEGER        NOT NULL,
    hub_id                     BIGINT         NOT NULL REFERENCES hubs (id),
    distance_from_previous_km  NUMERIC(10, 2) NOT NULL,
    eta_from_previous_minutes  INTEGER        NOT NULL,
    CONSTRAINT uk_route_stops_sequence UNIQUE (route_id, stop_sequence),
    CONSTRAINT ck_route_stops_sequence CHECK (stop_sequence >= 1),
    CONSTRAINT ck_route_stops_leg CHECK (distance_from_previous_km >= 0 AND eta_from_previous_minutes >= 0)
);
CREATE INDEX idx_route_stops_hub ON route_stops (hub_id);

CREATE TABLE shipments (
    id                    BIGSERIAL      PRIMARY KEY,
    tracking_id           VARCHAR(20)    NOT NULL,
    sender                VARCHAR(100)   NOT NULL,
    receiver              VARCHAR(100)   NOT NULL,
    weight_kg             NUMERIC(10, 2) NOT NULL,
    priority              VARCHAR(10)    NOT NULL,
    status                VARCHAR(20)    NOT NULL,
    source_hub_id         BIGINT         NOT NULL REFERENCES hubs (id),
    destination_hub_id    BIGINT         NOT NULL REFERENCES hubs (id),
    route_id              BIGINT         NOT NULL REFERENCES routes (id),
    expected_delivery_at  TIMESTAMPTZ    NOT NULL,
    vehicle_id            BIGINT         REFERENCES vehicles (id),
    driver_id             BIGINT         REFERENCES staff (id),
    loader_id             BIGINT         REFERENCES staff (id),
    estimated_cost        NUMERIC(12, 2),
    created_at            TIMESTAMPTZ    NOT NULL,
    assigned_at           TIMESTAMPTZ,
    delivered_at          TIMESTAMPTZ,
    version               BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT uk_shipments_tracking_id UNIQUE (tracking_id),
    CONSTRAINT ck_shipments_weight CHECK (weight_kg > 0),
    CONSTRAINT ck_shipments_hubs CHECK (source_hub_id <> destination_hub_id),
    CONSTRAINT ck_shipments_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT ck_shipments_status CHECK (status IN ('CREATED', 'PACKED', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'FAILED')),
    CONSTRAINT ck_shipments_assignment CHECK (status = 'CREATED' OR (vehicle_id IS NOT NULL AND driver_id IS NOT NULL))
);
CREATE INDEX idx_shipments_status ON shipments (status);
CREATE INDEX idx_shipments_source_hub ON shipments (source_hub_id);
CREATE INDEX idx_shipments_destination_hub ON shipments (destination_hub_id);
CREATE INDEX idx_shipments_vehicle ON shipments (vehicle_id);
CREATE INDEX idx_shipments_driver ON shipments (driver_id);
CREATE INDEX idx_shipments_loader ON shipments (loader_id);
CREATE INDEX idx_shipments_route ON shipments (route_id);
CREATE INDEX idx_shipments_expected_delivery ON shipments (expected_delivery_at);
CREATE INDEX idx_shipments_created_at ON shipments (created_at);
CREATE INDEX idx_shipments_assigned_at ON shipments (assigned_at);

CREATE TABLE tracking_events (
    id           BIGSERIAL    PRIMARY KEY,
    shipment_id  BIGINT       NOT NULL REFERENCES shipments (id) ON DELETE CASCADE,
    status       VARCHAR(20)  NOT NULL,
    location     VARCHAR(150),
    description  VARCHAR(255),
    event_time   TIMESTAMPTZ  NOT NULL,
    created_by   VARCHAR(150),
    CONSTRAINT ck_tracking_events_status CHECK (status IN ('CREATED', 'PACKED', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'FAILED'))
);
CREATE INDEX idx_tracking_events_shipment ON tracking_events (shipment_id, event_time);
