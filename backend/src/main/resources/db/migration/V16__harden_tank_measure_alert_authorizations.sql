ALTER TABLE tank_measures
    ADD COLUMN measure_status VARCHAR(20) NOT NULL DEFAULT 'VALID',
    ADD COLUMN invalidated_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN invalidated_by_id BIGINT,
    ADD COLUMN invalidation_reason VARCHAR(500),
    ADD CONSTRAINT ck_tank_measures_status CHECK (measure_status IN ('VALID', 'INVALIDATED')),
    ADD CONSTRAINT fk_tank_measures_invalidated_by FOREIGN KEY (invalidated_by_id) REFERENCES app_users(id),
    ADD CONSTRAINT ck_tank_measures_invalidation CHECK (
        (measure_status = 'VALID' AND invalidated_at IS NULL AND invalidated_by_id IS NULL AND invalidation_reason IS NULL)
        OR
        (measure_status = 'INVALIDATED' AND invalidated_at IS NOT NULL AND invalidated_by_id IS NOT NULL AND invalidation_reason IS NOT NULL)
    );

ALTER TABLE alerts
    ADD COLUMN investigation_note VARCHAR(1000),
    ADD COLUMN investigated_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN investigated_by_id BIGINT,
    ADD COLUMN source_measure_id BIGINT,
    ADD CONSTRAINT fk_alerts_investigated_by FOREIGN KEY (investigated_by_id) REFERENCES app_users(id),
    ADD CONSTRAINT fk_alerts_source_measure FOREIGN KEY (source_measure_id) REFERENCES tank_measures(id),
    ADD CONSTRAINT ck_alerts_investigation CHECK (
        (investigation_note IS NULL AND investigated_at IS NULL AND investigated_by_id IS NULL)
        OR
        (investigation_note IS NOT NULL AND investigated_at IS NOT NULL AND investigated_by_id IS NOT NULL)
    );

CREATE INDEX idx_tank_measures_status ON tank_measures(tank_id, measure_status, measured_at DESC);
CREATE INDEX idx_alerts_source_measure ON alerts(source_measure_id);
