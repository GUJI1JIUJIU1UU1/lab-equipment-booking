CREATE TABLE lab_equipment (
    equipment_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(100) NOT NULL,
    location VARCHAR(100) NOT NULL,
    description VARCHAR(2000) NOT NULL DEFAULT '',
    status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT uk_equipment_code UNIQUE (code),
    CONSTRAINT ck_equipment_status CHECK (status IN ('AVAILABLE', 'MAINTENANCE'))
);

-- Shared C schema only: B reads occupation and never writes reservations.
-- All TIMESTAMP values use UTC, like A. C must expire stale PENDING rows
-- in its own transaction before inserting a replacement for the same slot.
CREATE TABLE lab_reservation (
    reservation_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    equipment_id BIGINT NOT NULL,
    slot_start TIMESTAMP(6) NOT NULL,
    slot_end TIMESTAMP(6) NOT NULL,
    purpose VARCHAR(200) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    review_reason VARCHAR(200),
    reviewed_by BIGINT,
    reviewed_at TIMESTAMP(6),
    cancelled_at TIMESTAMP(6),
    active_slot TIMESTAMP(6) GENERATED ALWAYS AS
        (CASE WHEN status IN ('PENDING', 'APPROVED') THEN slot_start ELSE NULL END),
    CONSTRAINT uk_reservation_active_slot UNIQUE (equipment_id, active_slot),
    CONSTRAINT fk_reservation_equipment FOREIGN KEY (equipment_id) REFERENCES lab_equipment(equipment_id),
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES sys_user(user_id),
    CONSTRAINT fk_reservation_reviewer FOREIGN KEY (reviewed_by) REFERENCES sys_user(user_id),
    CONSTRAINT ck_reservation_status CHECK (status IN ('PENDING', 'APPROVED', 'CANCELLED', 'REJECTED', 'EXPIRED')),
    CONSTRAINT ck_reservation_interval CHECK (slot_end > slot_start)
);
CREATE INDEX ix_reservation_equipment_time ON lab_reservation(equipment_id, slot_start);
