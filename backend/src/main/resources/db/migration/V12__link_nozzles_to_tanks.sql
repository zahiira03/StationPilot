ALTER TABLE nozzles
    ADD COLUMN tank_id BIGINT;

-- Before V12, one grade could belong to only one tank. This makes the
-- historical nozzle-to-grade relation safely convertible to nozzle-to-tank.
UPDATE nozzles AS nozzle
SET tank_id = tank.id
FROM tanks AS tank
WHERE tank.grade_id = nozzle.grade_id;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM nozzles WHERE tank_id IS NULL) THEN
        RAISE EXCEPTION 'V12 migration failed: at least one nozzle has no matching tank';
    END IF;
END $$;

ALTER TABLE nozzles
    ALTER COLUMN tank_id SET NOT NULL,
    ADD CONSTRAINT fk_nozzles_tank
        FOREIGN KEY (tank_id) REFERENCES tanks(id);

CREATE INDEX idx_nozzles_tank_id ON nozzles(tank_id);

ALTER TABLE nozzles
    DROP CONSTRAINT fk_nozzles_grade,
    DROP COLUMN grade_id;

ALTER TABLE tanks
    DROP CONSTRAINT uk_tanks_grade_id;

CREATE INDEX idx_tanks_grade_id ON tanks(grade_id);
