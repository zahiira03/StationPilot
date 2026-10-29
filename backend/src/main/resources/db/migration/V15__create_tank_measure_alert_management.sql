ALTER TABLE tank_measures
    ADD COLUMN theoretical_stock DOUBLE PRECISION NOT NULL DEFAULT 0,
    ADD COLUMN stock_difference DOUBLE PRECISION NOT NULL DEFAULT 0,
    ADD COLUMN remark VARCHAR(500),
    ADD COLUMN performed_by_id BIGINT;

UPDATE tank_measures measure
SET performed_by_id = (
    SELECT user_account.id
    FROM app_users user_account
    JOIN tanks tank ON tank.id = measure.tank_id
    WHERE user_account.station_id = tank.station_id
    ORDER BY user_account.id
    LIMIT 1
);

DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM tank_measures WHERE performed_by_id IS NULL) THEN
        RAISE EXCEPTION 'V15 migration failed: existing tank measures have no station user';
    END IF;
END $$;

ALTER TABLE tank_measures
    ALTER COLUMN performed_by_id SET NOT NULL,
    ADD CONSTRAINT fk_tank_measures_performed_by FOREIGN KEY (performed_by_id) REFERENCES app_users(id),
    ADD CONSTRAINT ck_tank_measures_stock CHECK (measured_stock >= 0),
    ADD CONSTRAINT ck_tank_measures_water CHECK (water_level IS NULL OR water_level >= 0);

CREATE INDEX idx_tank_measures_tank_measured
    ON tank_measures(tank_id, measured_at DESC);

ALTER TABLE alerts DROP CONSTRAINT alerts_alert_status_check;
ALTER TABLE alerts DROP CONSTRAINT alerts_alert_type_check;

ALTER TABLE alerts
    ADD COLUMN last_detected_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN acknowledged_at TIMESTAMP WITHOUT TIME ZONE,
    ADD COLUMN acknowledged_by_id BIGINT,
    ADD COLUMN resolved_by_id BIGINT,
    ADD COLUMN resolution_comment VARCHAR(500),
    ADD CONSTRAINT alerts_alert_status_check CHECK (alert_status IN ('OPEN', 'ACKNOWLEDGED', 'RESOLVED')),
    ADD CONSTRAINT alerts_alert_type_check CHECK (alert_type IN (
        'LOW_STOCK', 'CRITICAL_STOCK', 'STOCK_UNAVAILABLE', 'STOCK_EMPTY', 'STOCK_DISCREPANCY'
    )),
    ADD CONSTRAINT fk_alerts_acknowledged_by FOREIGN KEY (acknowledged_by_id) REFERENCES app_users(id),
    ADD CONSTRAINT fk_alerts_resolved_by FOREIGN KEY (resolved_by_id) REFERENCES app_users(id);

UPDATE alerts SET last_detected_at = COALESCE(created_at, CURRENT_TIMESTAMP);
UPDATE alerts SET code = 'ALT-MIGRATED-' || id WHERE code IS NULL OR BTRIM(code) = '';
ALTER TABLE alerts ALTER COLUMN last_detected_at SET NOT NULL;
ALTER TABLE alerts ALTER COLUMN code SET NOT NULL;
ALTER TABLE alerts ADD CONSTRAINT uk_alerts_code UNIQUE (code);

CREATE UNIQUE INDEX uk_alerts_active_tank_type
    ON alerts(tank_id, alert_type)
    WHERE alert_status IN ('OPEN', 'ACKNOWLEDGED');

CREATE INDEX idx_alerts_tank_created ON alerts(tank_id, created_at DESC);
CREATE INDEX idx_alerts_status_severity ON alerts(alert_status, alert_severity);
