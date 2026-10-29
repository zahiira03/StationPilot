ALTER TABLE tanks DROP CONSTRAINT tanks_status_check;

ALTER TABLE grades ADD COLUMN station_id BIGINT;
UPDATE grades grade
SET station_id = (SELECT MIN(tank.station_id) FROM tanks tank WHERE tank.grade_id = grade.id);
DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM grades WHERE station_id IS NULL) THEN
        RAISE EXCEPTION 'V13 migration failed: a grade cannot be assigned to a station';
    END IF;
END $$;
ALTER TABLE grades
    ALTER COLUMN station_id SET NOT NULL,
    ADD CONSTRAINT fk_grades_station FOREIGN KEY (station_id) REFERENCES stations(id),
    DROP CONSTRAINT uk_grades_code,
    ADD CONSTRAINT uk_grades_station_code UNIQUE (station_id, code);

ALTER TABLE tanks
    RENAME COLUMN status TO stock_level;

ALTER TABLE tanks
    ADD COLUMN usable_capacity DOUBLE PRECISION,
    ADD COLUMN minimum_operational_stock DOUBLE PRECISION NOT NULL DEFAULT 0,
    ADD COLUMN operational_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

UPDATE tanks SET usable_capacity = capacity * 0.95;

UPDATE tanks
SET stock_level = CASE
    WHEN current_stock = 0 THEN 'EMPTY'
    WHEN current_stock <= minimum_operational_stock THEN 'UNAVAILABLE'
    WHEN current_stock <= critical_level THEN 'CRITICAL'
    WHEN current_stock <= minimum_alert_level THEN 'LOW'
    ELSE 'NORMAL'
END;

ALTER TABLE tanks
    ALTER COLUMN usable_capacity SET NOT NULL,
    ALTER COLUMN stock_level SET NOT NULL,
    ADD CONSTRAINT uk_tanks_station_code UNIQUE (station_id, code),
    ADD CONSTRAINT ck_tanks_capacity_positive CHECK (capacity > 0),
    ADD CONSTRAINT ck_tanks_thresholds CHECK (
        minimum_operational_stock >= 0
        AND minimum_operational_stock < critical_level
        AND critical_level < minimum_alert_level
        AND minimum_alert_level < usable_capacity
        AND usable_capacity <= capacity
    ),
    ADD CONSTRAINT ck_tanks_stock_range CHECK (
        current_stock >= 0 AND current_stock <= usable_capacity
    ),
    ADD CONSTRAINT ck_tanks_stock_level CHECK (
        stock_level IN ('NORMAL', 'LOW', 'CRITICAL', 'UNAVAILABLE', 'EMPTY')
    ),
    ADD CONSTRAINT ck_tanks_operational_status CHECK (
        operational_status IN ('ACTIVE', 'MAINTENANCE', 'OUT_OF_SERVICE')
    );

ALTER TABLE stock_movements
    ALTER COLUMN shop_item_id DROP NOT NULL,
    ALTER COLUMN quantity TYPE DOUBLE PRECISION USING quantity::DOUBLE PRECISION,
    ALTER COLUMN stock_before TYPE DOUBLE PRECISION USING stock_before::DOUBLE PRECISION,
    ALTER COLUMN stock_after TYPE DOUBLE PRECISION USING stock_after::DOUBLE PRECISION,
    ADD COLUMN tank_id BIGINT,
    ADD CONSTRAINT fk_stock_movements_tank FOREIGN KEY (tank_id) REFERENCES tanks(id),
    ADD CONSTRAINT ck_stock_movements_single_resource CHECK (
        (shop_item_id IS NOT NULL AND tank_id IS NULL)
        OR (shop_item_id IS NULL AND tank_id IS NOT NULL)
    );

ALTER TABLE stock_movements DROP CONSTRAINT ck_stock_movements_balance;
ALTER TABLE stock_movements ADD CONSTRAINT ck_stock_movements_balance CHECK (
    ABS(stock_after - (stock_before + quantity)) < 0.000001
);

ALTER TABLE stock_movements DROP CONSTRAINT ck_stock_movements_type;
ALTER TABLE stock_movements ADD CONSTRAINT ck_stock_movements_type CHECK (
    movement_type IN (
        'INITIAL_STOCK', 'PURCHASE', 'SALE', 'SALE_CANCELLATION', 'REFUND',
        'MANUAL_ADJUSTMENT', 'LOSS', 'DAMAGE', 'FUEL_SALE', 'DELIVERY_RECEIPT',
        'TRANSFER_IN', 'TRANSFER_OUT', 'CUSTOMER_DELIVERY', 'SPILL_OR_LOSS',
        'POSITIVE_ADJUSTMENT', 'NEGATIVE_ADJUSTMENT', 'DRAINING', 'RECOVERY'
    )
);

CREATE INDEX idx_stock_movements_tank_created
    ON stock_movements(tank_id, created_at DESC);
