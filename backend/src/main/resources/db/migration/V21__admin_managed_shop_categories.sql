CREATE TABLE shop_categories (
    id BIGSERIAL PRIMARY KEY,
    station_id BIGINT NOT NULL REFERENCES stations(id),
    code VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    normalized_name VARCHAR(100) NOT NULL,
    CONSTRAINT uk_shop_categories_station_code UNIQUE (station_id, code),
    CONSTRAINT uk_shop_categories_station_name UNIQUE (station_id, normalized_name)
);

INSERT INTO shop_categories(station_id, code, name, normalized_name)
SELECT station_id, category, label, lower(label)
FROM (
    SELECT DISTINCT station_id, category,
        CASE category
            WHEN 'BEVERAGES' THEN 'Boissons'
            WHEN 'SNACKS' THEN 'Snacks'
            WHEN 'CAR_CARE' THEN 'Entretien automobile'
            WHEN 'OILS_AND_FLUIDS' THEN 'Huiles et fluides'
            WHEN 'ACCESSORIES' THEN 'Accessoires'
            WHEN 'OTHER' THEN 'Autres'
            ELSE category
        END AS label
    FROM shop_items
) existing;

ALTER TABLE shop_items DROP CONSTRAINT ck_shop_items_category;
ALTER TABLE shop_items ALTER COLUMN category TYPE VARCHAR(64);
ALTER TABLE shop_items ALTER COLUMN category DROP DEFAULT;
ALTER TABLE shop_items ADD CONSTRAINT fk_shop_items_category
    FOREIGN KEY (station_id, category) REFERENCES shop_categories(station_id, code);
