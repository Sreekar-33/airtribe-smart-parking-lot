-- =====================================================================
-- Smart Parking Lot — relational schema
-- Engine assumed: MySQL 8 / PostgreSQL 14+. Both support the syntax below.
-- =====================================================================

-- ---------------------------------------------------------------------
-- Vehicles known to the system. We don't require pre-registration; rows
-- are upserted on first check-in. License plate is the natural key.
-- ---------------------------------------------------------------------
CREATE TABLE vehicle (
    license_plate   VARCHAR(20)  PRIMARY KEY,
    vehicle_type    VARCHAR(16)  NOT NULL CHECK (vehicle_type IN ('MOTORCYCLE', 'CAR', 'BUS')),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- Floors. Static topology — created once when the lot is provisioned.
-- ---------------------------------------------------------------------
CREATE TABLE parking_floor (
    floor_number    INT          PRIMARY KEY,
    label           VARCHAR(64)  NOT NULL
);

-- ---------------------------------------------------------------------
-- Spots. Occupancy is denormalized onto the row (occupant_plate) so the
-- "find an available spot" query is a simple WHERE occupant_plate IS NULL.
-- The unique constraint on occupant_plate guarantees one car can never be
-- recorded as occupying two spots at once.
-- ---------------------------------------------------------------------
CREATE TABLE parking_spot (
    spot_id           VARCHAR(32)  PRIMARY KEY,
    floor_number      INT          NOT NULL REFERENCES parking_floor(floor_number),
    spot_type         VARCHAR(16)  NOT NULL CHECK (spot_type IN ('MOTORCYCLE', 'COMPACT', 'LARGE')),
    occupant_plate    VARCHAR(20)  NULL REFERENCES vehicle(license_plate),
    version           BIGINT       NOT NULL DEFAULT 0,  -- optimistic locking
    UNIQUE (occupant_plate)
);

CREATE INDEX idx_spot_lookup ON parking_spot (floor_number, spot_type, occupant_plate);

-- ---------------------------------------------------------------------
-- Tickets. exit_time IS NULL means the session is still active. The
-- partial unique index enforces "at most one active ticket per vehicle"
-- — a database-level guarantee against duplicate check-ins under races.
-- ---------------------------------------------------------------------
CREATE TABLE ticket (
    ticket_id        VARCHAR(36)  PRIMARY KEY,
    license_plate    VARCHAR(20)  NOT NULL REFERENCES vehicle(license_plate),
    spot_id          VARCHAR(32)  NOT NULL REFERENCES parking_spot(spot_id),
    entry_time       TIMESTAMP    NOT NULL,
    exit_time        TIMESTAMP    NULL,
    status           VARCHAR(16)  NOT NULL CHECK (status IN ('ACTIVE','PAID','LOST')),
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Postgres syntax — for MySQL use a generated column or trigger.
CREATE UNIQUE INDEX uniq_active_ticket_per_plate
    ON ticket (license_plate)
    WHERE exit_time IS NULL;

CREATE INDEX idx_ticket_status      ON ticket (status);
CREATE INDEX idx_ticket_entry_time  ON ticket (entry_time);

-- ---------------------------------------------------------------------
-- Payments. One ticket can in principle have several attempts (e.g. card
-- declined, retried), so the relationship is one-to-many even though the
-- happy path is one-to-one.
-- ---------------------------------------------------------------------
CREATE TABLE payment (
    payment_id    VARCHAR(36)    PRIMARY KEY,
    ticket_id     VARCHAR(36)    NOT NULL REFERENCES ticket(ticket_id),
    amount        DECIMAL(10,2)  NOT NULL,
    status        VARCHAR(16)    NOT NULL CHECK (status IN ('PENDING','COMPLETED','FAILED')),
    paid_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payment_ticket ON payment (ticket_id);
