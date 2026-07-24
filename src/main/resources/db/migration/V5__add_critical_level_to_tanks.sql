ALTER TABLE tanks
    ADD COLUMN IF NOT EXISTS critical_level DOUBLE PRECISION;

UPDATE tanks
SET critical_level = 0
WHERE critical_level IS NULL;

ALTER TABLE tanks
    ALTER COLUMN critical_level SET DEFAULT 0,
ALTER COLUMN critical_level SET NOT NULL;