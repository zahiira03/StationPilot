CREATE TABLE notification_deliveries (
 id BIGSERIAL PRIMARY KEY, alert_id BIGINT, channel VARCHAR(10) NOT NULL CHECK(channel IN ('EMAIL','SMS')),
 recipient VARCHAR(255) NOT NULL, subject VARCHAR(200) NOT NULL, body TEXT NOT NULL,
 attempts INTEGER NOT NULL DEFAULT 0, next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL,
 delivered_at TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_notification_pending ON notification_deliveries(next_attempt_at) WHERE delivered_at IS NULL;

ALTER TABLE alerts DROP CONSTRAINT alerts_alert_type_check;
ALTER TABLE alerts ADD CONSTRAINT alerts_alert_type_check CHECK(alert_type IN (
 'LOW_STOCK','CRITICAL_STOCK','STOCK_UNAVAILABLE','STOCK_EMPTY','STOCK_DISCREPANCY','TEMPERATURE_ANOMALY','WATER_CONTAMINATION'
));
