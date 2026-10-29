ALTER TABLE stock_movements
    ADD COLUMN operation_key VARCHAR(100);

CREATE UNIQUE INDEX uk_stock_movements_tank_operation
    ON stock_movements(operation_key, tank_id, movement_type)
    WHERE operation_key IS NOT NULL AND tank_id IS NOT NULL;

ALTER TABLE stock_movements
    ADD CONSTRAINT ck_stock_movements_tank_operation_key CHECK (
        tank_id IS NULL OR operation_key IS NOT NULL
    );
