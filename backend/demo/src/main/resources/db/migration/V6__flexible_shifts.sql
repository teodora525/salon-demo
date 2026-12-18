-- =====================================================
-- V6: Flexible shift templates & per-worker custom shifts
-- =====================================================

-- 1. Enhance shift_definitions into flexible named shift templates per salon
ALTER TABLE shift_definitions DROP CONSTRAINT IF EXISTS uk_shift_definitions_salon_type;
ALTER TABLE shift_definitions ALTER COLUMN shift_type DROP NOT NULL;

ALTER TABLE shift_definitions ADD COLUMN IF NOT EXISTS name VARCHAR(60);
ALTER TABLE shift_definitions ADD COLUMN IF NOT EXISTS color VARCHAR(20) NOT NULL DEFAULT '#3b82f6';
ALTER TABLE shift_definitions ADD COLUMN IF NOT EXISTS sort_order INT NOT NULL DEFAULT 0;
ALTER TABLE shift_definitions ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE shift_definitions
SET name = CASE
    WHEN shift_type = 'FIRST_SHIFT' THEN 'Prva smena'
    WHEN shift_type = 'SECOND_SHIFT' THEN 'Druga smena'
    ELSE 'Smena'
END,
color = CASE
    WHEN shift_type = 'FIRST_SHIFT' THEN '#3b82f6'
    WHEN shift_type = 'SECOND_SHIFT' THEN '#10b981'
    ELSE '#8b5cf6'
END,
sort_order = CASE
    WHEN shift_type = 'FIRST_SHIFT' THEN 1
    WHEN shift_type = 'SECOND_SHIFT' THEN 2
    ELSE 10
END
WHERE name IS NULL;

ALTER TABLE shift_definitions ALTER COLUMN name SET NOT NULL;

-- Ensure every salon has default Prva smena and Druga smena definitions if missing
INSERT INTO shift_definitions (salon_id, name, shift_type, start_time, end_time, color, sort_order, active)
SELECT s.id, 'Prva smena', 'FIRST_SHIFT', TIME '08:00:00', TIME '14:00:00', '#3b82f6', 1, TRUE
FROM salons s
WHERE NOT EXISTS (
    SELECT 1 FROM shift_definitions sd WHERE sd.salon_id = s.id AND sd.shift_type = 'FIRST_SHIFT'
);

INSERT INTO shift_definitions (salon_id, name, shift_type, start_time, end_time, color, sort_order, active)
SELECT s.id, 'Druga smena', 'SECOND_SHIFT', TIME '14:00:00', TIME '20:00:00', '#10b981', 2, TRUE
FROM salons s
WHERE NOT EXISTS (
    SELECT 1 FROM shift_definitions sd WHERE sd.salon_id = s.id AND sd.shift_type = 'SECOND_SHIFT'
);

CREATE INDEX IF NOT EXISTS idx_shift_definitions_salon ON shift_definitions (salon_id, active);

-- 2. Enhance shift_assignments with optional shift_definition_id & custom start/end times
ALTER TABLE shift_assignments
    ADD COLUMN IF NOT EXISTS shift_definition_id UUID REFERENCES shift_definitions(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS custom_start_time TIME,
    ADD COLUMN IF NOT EXISTS custom_end_time TIME;

UPDATE shift_assignments sa
SET shift_definition_id = sd.id
FROM shift_definitions sd
WHERE sa.salon_id = sd.salon_id
  AND sa.shift_definition_id IS NULL
  AND sa.shift_type IN ('FIRST_SHIFT', 'SECOND_SHIFT')
  AND sa.shift_type = sd.shift_type;

-- 3. Enhance shift_overrides with optional shift_definition_id & custom start/end times
ALTER TABLE shift_overrides
    ADD COLUMN IF NOT EXISTS shift_definition_id UUID REFERENCES shift_definitions(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS custom_start_time TIME,
    ADD COLUMN IF NOT EXISTS custom_end_time TIME;

UPDATE shift_overrides so
SET shift_definition_id = sd.id
FROM shift_definitions sd
WHERE so.salon_id = sd.salon_id
  AND so.shift_definition_id IS NULL
  AND so.shift_type IN ('FIRST_SHIFT', 'SECOND_SHIFT')
  AND so.shift_type = sd.shift_type;
