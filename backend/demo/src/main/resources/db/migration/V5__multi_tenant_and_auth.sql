-- =====================================================
-- V5: Multi-Tenant SaaS Core + Users & JWT Auth
-- =====================================================

-- 1. Salons (tenants)
CREATE TABLE salons (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name               VARCHAR(100) NOT NULL,
    slug               VARCHAR(100) NOT NULL UNIQUE,
    phone              VARCHAR(30),
    address            VARCHAR(255),
    logo_url           VARCHAR(500),
    currency           VARCHAR(10)  NOT NULL DEFAULT 'RSD',
    timezone           VARCHAR(50)  NOT NULL DEFAULT 'Europe/Belgrade',
    status             VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    max_workers_shift1 INT          DEFAULT 3,
    max_workers_shift2 INT          DEFAULT 3,
    invoice_sequence   BIGINT       NOT NULL DEFAULT 0,
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP
);

CREATE UNIQUE INDEX idx_salons_slug ON salons (slug);
CREATE INDEX idx_salons_status ON salons (status);

-- Migrate existing singleton salon_configuration row into salons (if present)
INSERT INTO salons (id, name, slug, max_workers_shift1, max_workers_shift2, status, active)
SELECT id, salon_name, 'default-salon', COALESCE(max_workers_shift1, 3), COALESCE(max_workers_shift2, 3), 'ACTIVE', TRUE
FROM salon_configuration
LIMIT 1
ON CONFLICT DO NOTHING;

-- Ensure at least one default salon exists for backfilling any legacy rows
INSERT INTO salons (id, name, slug, max_workers_shift1, max_workers_shift2, status, active)
SELECT 'c0000000-0000-0000-0000-000000000001'::uuid, 'Moj Salon', 'default-salon', 3, 3, 'ACTIVE', TRUE
WHERE NOT EXISTS (SELECT 1 FROM salons);

-- 2. Users (authentication & RBAC)
CREATE TABLE users (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    salon_id       UUID REFERENCES salons(id) ON DELETE CASCADE,
    employee_id    UUID REFERENCES employees(id) ON DELETE SET NULL,
    email          VARCHAR(150) NOT NULL UNIQUE,
    password_hash  VARCHAR(100) NOT NULL,
    first_name     VARCHAR(50)  NOT NULL,
    last_name      VARCHAR(50)  NOT NULL,
    role           VARCHAR(30)  NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    email_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at  TIMESTAMP,
    created_at     TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at     TIMESTAMP
);

CREATE UNIQUE INDEX idx_users_email ON users (email);
CREATE INDEX idx_users_salon_id ON users (salon_id);

-- 3. Refresh tokens
CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP    NOT NULL,
    revoked    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);

-- 4. Add salon_id to all tenant-scoped tables and backfill existing rows
DO $$
DECLARE
    default_salon_id UUID;
BEGIN
    SELECT id INTO default_salon_id FROM salons ORDER BY created_at ASC LIMIT 1;

    -- employees
    ALTER TABLE employees ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE employees SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE employees ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE employees ADD CONSTRAINT fk_employees_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- clients
    ALTER TABLE clients ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE clients SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE clients ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE clients ADD CONSTRAINT fk_clients_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- services
    ALTER TABLE services ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE services SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE services ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE services ADD CONSTRAINT fk_services_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- products
    ALTER TABLE products ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE products SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE products ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE products ADD CONSTRAINT fk_products_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- shift_definitions
    ALTER TABLE shift_definitions ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE shift_definitions SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE shift_definitions ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE shift_definitions ADD CONSTRAINT fk_shift_definitions_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- shift_assignments
    ALTER TABLE shift_assignments ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE shift_assignments SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE shift_assignments ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE shift_assignments ADD CONSTRAINT fk_shift_assignments_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- shift_overrides
    ALTER TABLE shift_overrides ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE shift_overrides SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE shift_overrides ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE shift_overrides ADD CONSTRAINT fk_shift_overrides_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- vacation_periods
    ALTER TABLE vacation_periods ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE vacation_periods SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE vacation_periods ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE vacation_periods ADD CONSTRAINT fk_vacation_periods_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- salon_working_hours
    ALTER TABLE salon_working_hours ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE salon_working_hours SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE salon_working_hours ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE salon_working_hours ADD CONSTRAINT fk_salon_working_hours_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- salon_special_days
    ALTER TABLE salon_special_days ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE salon_special_days SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE salon_special_days ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE salon_special_days ADD CONSTRAINT fk_salon_special_days_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- appointments
    ALTER TABLE appointments ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE appointments SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE appointments ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE appointments ADD CONSTRAINT fk_appointments_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- invoices
    ALTER TABLE invoices ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE invoices SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE invoices ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE invoices ADD CONSTRAINT fk_invoices_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- invoice_line_items
    ALTER TABLE invoice_line_items ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE invoice_line_items SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE invoice_line_items ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE invoice_line_items ADD CONSTRAINT fk_invoice_line_items_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;

    -- notifications
    ALTER TABLE notifications ADD COLUMN IF NOT EXISTS salon_id UUID;
    UPDATE notifications SET salon_id = default_salon_id WHERE salon_id IS NULL;
    ALTER TABLE notifications ALTER COLUMN salon_id SET NOT NULL;
    ALTER TABLE notifications ADD CONSTRAINT fk_notifications_salon FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE;
END $$;

-- 5. Replace global unique constraints/indexes with per-salon composite constraints
ALTER TABLE services DROP CONSTRAINT IF EXISTS services_code_key;
DROP INDEX IF EXISTS idx_service_code;
ALTER TABLE services ADD CONSTRAINT uk_services_salon_code UNIQUE (salon_id, code);

ALTER TABLE products DROP CONSTRAINT IF EXISTS products_code_key;
DROP INDEX IF EXISTS idx_product_code;
ALTER TABLE products ADD CONSTRAINT uk_products_salon_code UNIQUE (salon_id, code);

ALTER TABLE shift_definitions DROP CONSTRAINT IF EXISTS shift_definitions_shift_type_key;
ALTER TABLE shift_definitions ADD CONSTRAINT uk_shift_definitions_salon_type UNIQUE (salon_id, shift_type);

ALTER TABLE salon_working_hours DROP CONSTRAINT IF EXISTS salon_working_hours_day_of_week_key;
ALTER TABLE salon_working_hours ADD CONSTRAINT uk_salon_working_hours_salon_dow UNIQUE (salon_id, day_of_week);

ALTER TABLE salon_special_days DROP CONSTRAINT IF EXISTS salon_special_days_date_key;
ALTER TABLE salon_special_days ADD CONSTRAINT uk_salon_special_days_salon_date UNIQUE (salon_id, date);

ALTER TABLE invoices DROP CONSTRAINT IF EXISTS invoices_invoice_number_key;
DROP INDEX IF EXISTS idx_invoice_number;
ALTER TABLE invoices ADD CONSTRAINT uk_invoices_salon_number UNIQUE (salon_id, invoice_number);

-- 6. Performance indexes on salon_id
CREATE INDEX idx_employees_salon          ON employees (salon_id, active);
CREATE INDEX idx_clients_salon            ON clients (salon_id, active);
CREATE INDEX idx_services_salon           ON services (salon_id, active);
CREATE INDEX idx_products_salon           ON products (salon_id, active);
CREATE INDEX idx_shift_assignments_salon  ON shift_assignments (salon_id);
CREATE INDEX idx_shift_overrides_salon    ON shift_overrides (salon_id, date);
CREATE INDEX idx_vacation_periods_salon   ON vacation_periods (salon_id);
CREATE INDEX idx_salon_working_hours_sal  ON salon_working_hours (salon_id);
CREATE INDEX idx_salon_special_days_sal   ON salon_special_days (salon_id, date);
CREATE INDEX idx_appointments_salon_start ON appointments (salon_id, start_time);
CREATE INDEX idx_invoices_salon_date      ON invoices (salon_id, invoice_date);
CREATE INDEX idx_invoice_line_items_salon ON invoice_line_items (salon_id);
CREATE INDEX idx_notifications_salon      ON notifications (salon_id, status);

-- 7. Drop legacy singleton salon_configuration table
DROP TABLE IF EXISTS salon_configuration;
