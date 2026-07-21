ALTER TABLE pumps
    RENAME COLUMN island TO island_code;

ALTER TABLE pumps
    ALTER COLUMN island_code SET NOT NULL;