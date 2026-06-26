CREATE TABLE locations (
                           id BIGSERIAL PRIMARY KEY,
                           name VARCHAR(100) NOT NULL UNIQUE,
                           city VARCHAR(100) NOT NULL,
                           address VARCHAR(255) NOT NULL
);

CREATE TABLE desks (
                       id BIGSERIAL PRIMARY KEY,
                       location_id BIGINT NOT NULL,
                       code VARCHAR(50) NOT NULL UNIQUE,
                       floor_number INTEGER NOT NULL,
                       area VARCHAR(100) NOT NULL,
                       active BOOLEAN NOT NULL DEFAULT TRUE,

                       CONSTRAINT fk_desks_location
                           FOREIGN KEY (location_id)
                               REFERENCES locations (id)
);

CREATE TABLE desk_features (
                               desk_id BIGINT NOT NULL,
                               feature VARCHAR(50) NOT NULL,

                               PRIMARY KEY (desk_id, feature),

                               CONSTRAINT fk_desk_features_desk
                                   FOREIGN KEY (desk_id)
                                       REFERENCES desks (id)
                                       ON DELETE CASCADE,

                               CONSTRAINT chk_desk_features_feature
                                   CHECK (feature IN ('HEIGHT_ADJUSTABLE', 'DUAL_MONITOR', 'QUIET_AREA'))
);

CREATE TABLE reservations (
                              id BIGSERIAL PRIMARY KEY,
                              desk_id BIGINT NOT NULL,
                              user_id VARCHAR(100) NOT NULL,
                              booking_date DATE NOT NULL,
                              status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                              created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              cancelled_at TIMESTAMPTZ,

                              CONSTRAINT fk_reservations_desk
                                  FOREIGN KEY (desk_id)
                                      REFERENCES desks (id),

                              CONSTRAINT chk_reservations_status
                                  CHECK (status IN ('ACTIVE', 'CANCELLED')),

                              CONSTRAINT chk_reservations_cancelled_at
                                  CHECK (
                                      (status = 'ACTIVE' AND cancelled_at IS NULL)
                                          OR
                                      (status = 'CANCELLED' AND cancelled_at IS NOT NULL)
                                      )
);

-- A desk can only have one active reservation for the same date.
-- Cancelled reservations are ignored by this index and therefore do not block availability.
CREATE UNIQUE INDEX uk_reservations_active_desk_date
    ON reservations (desk_id, booking_date)
    WHERE status = 'ACTIVE';

-- A user can only have one active reservation for the same date.
-- This enforces the main booking rule also at database level.
CREATE UNIQUE INDEX uk_reservations_active_user_date
    ON reservations (user_id, booking_date)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_desks_location_id
    ON desks (location_id);

CREATE INDEX idx_desk_features_feature
    ON desk_features (feature);

CREATE INDEX idx_reservations_user_id
    ON reservations (user_id);

CREATE INDEX idx_reservations_booking_date
    ON reservations (booking_date);

CREATE INDEX idx_reservations_status
    ON reservations (status);