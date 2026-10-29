ALTER TABLE shop_items
    ADD COLUMN image_public_id VARCHAR(255),
    ADD COLUMN image_version BIGINT,
    ADD COLUMN image_secure_url VARCHAR(1000),
    ADD COLUMN image_alt_text VARCHAR(255);

ALTER TABLE shop_items
    ADD CONSTRAINT ck_shop_items_image_version_non_negative
        CHECK (image_version IS NULL OR image_version >= 0),
    ADD CONSTRAINT ck_shop_items_image_reference_complete
        CHECK (
            (image_public_id IS NULL AND image_version IS NULL AND image_secure_url IS NULL)
            OR
            (image_public_id IS NOT NULL AND image_version IS NOT NULL AND image_secure_url IS NOT NULL)
        );
