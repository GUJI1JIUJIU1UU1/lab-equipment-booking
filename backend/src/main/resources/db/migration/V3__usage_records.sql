CREATE TABLE lab_usage (
    usage_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL,
    actual_start TIMESTAMP(6) NOT NULL,
    actual_end TIMESTAMP(6),
    duration_seconds BIGINT,
    status VARCHAR(16) NOT NULL DEFAULT 'IN_USE',
    notes VARCHAR(1000) NOT NULL DEFAULT '',
    CONSTRAINT uk_usage_reservation UNIQUE (reservation_id),
    CONSTRAINT fk_usage_reservation FOREIGN KEY (reservation_id) REFERENCES lab_reservation(reservation_id),
    CONSTRAINT ck_usage_status CHECK (status IN ('IN_USE', 'COMPLETED')),
    CONSTRAINT ck_usage_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0),
    CONSTRAINT ck_usage_complete CHECK (
        (status = 'IN_USE' AND actual_end IS NULL AND duration_seconds IS NULL)
        OR (status = 'COMPLETED' AND actual_end IS NOT NULL AND duration_seconds IS NOT NULL AND actual_end >= actual_start))
);
