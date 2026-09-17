ALTER TABLE shop_items
    ADD COLUMN category VARCHAR(30) NOT NULL DEFAULT 'OTHER',
    ADD CONSTRAINT ck_shop_items_category CHECK (
        category IN ('BEVERAGES', 'SNACKS', 'CAR_CARE', 'OILS_AND_FLUIDS', 'ACCESSORIES', 'OTHER')
    );

CREATE INDEX idx_shop_items_station_category_active
    ON shop_items(station_id, category, active);
