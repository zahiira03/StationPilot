-- =====================================================
-- V3 - Update Grade and Tank
-- =====================================================

-- 1. Add the unique and mandatory code to grades
ALTER TABLE grades
    ADD COLUMN code VARCHAR(50);

-- Temporary values for existing grades
UPDATE grades
SET code = 'GRADE_' || id
WHERE code IS NULL;

ALTER TABLE grades
    ALTER COLUMN code SET NOT NULL;

ALTER TABLE grades
    ADD CONSTRAINT uk_grades_code UNIQUE (code);


-- 2. Update Grade columns
ALTER TABLE grades
ALTER COLUMN name TYPE VARCHAR(100);

ALTER TABLE grades
    ALTER COLUMN name SET NOT NULL;

ALTER TABLE grades
ALTER COLUMN price_per_liter TYPE DOUBLE PRECISION
    USING price_per_liter::DOUBLE PRECISION;

ALTER TABLE grades
    ALTER COLUMN price_per_liter SET NOT NULL;


-- 3. Make the Tank-Grade relationship OneToOne
ALTER TABLE tanks
    ALTER COLUMN grade_id SET NOT NULL;

ALTER TABLE tanks
    ADD CONSTRAINT uk_tanks_grade_id UNIQUE (grade_id);