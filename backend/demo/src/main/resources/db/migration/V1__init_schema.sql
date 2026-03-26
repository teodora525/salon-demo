-- =====================================================
-- V1: Kika Salon Management System - Initial Schema
-- =====================================================

-- Salon Configuration (singleton — stores admin PIN hash and salon settings)
CREATE TABLE salon_configuration (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    salon_name      VARCHAR(100) NOT NULL,
    admin_pin_hash  VARCHAR(100) NOT NULL
);

-- Employees
CREATE TABLE employees (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name            VARCHAR(50)  NOT NULL,
    last_name             VARCHAR(50)  NOT NULL,
    phone_number          VARCHAR(20)  NOT NULL,
    role                  VARCHAR(30)  NOT NULL,
    max_concurrent_appts  INT          NOT NULL DEFAULT 3,
    date_of_birth         DATE,
    patron_saint_day      VARCHAR(100),
    active                BOOLEAN      NOT NULL DEFAULT TRUE,
    version               BIGINT       NOT NULL DEFAULT 0,
    created_at            TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at            TIMESTAMP
);

CREATE INDEX idx_employee_active ON employees (active);
CREATE INDEX idx_employee_phone  ON employees (phone_number);

-- Clients
CREATE TABLE clients (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name        VARCHAR(50)  NOT NULL,
    last_name         VARCHAR(50)  NOT NULL,
    phone_number      VARCHAR(20)  NOT NULL,
    email             VARCHAR(100),
    gender            VARCHAR(10),
    date_of_birth     DATE,
    hairdresser_notes TEXT,
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    version           BIGINT       NOT NULL DEFAULT 0,
    created_at        TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMP
);

CREATE INDEX idx_client_phone  ON clients (phone_number);
CREATE INDEX idx_client_active ON clients (active);

-- Services
CREATE TABLE services (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code                  VARCHAR(20)    NOT NULL UNIQUE,
    name                  VARCHAR(100)   NOT NULL,
    price                 NUMERIC(10,2)  NOT NULL,
    base_duration_minutes INT            NOT NULL,
    active                BOOLEAN        NOT NULL DEFAULT TRUE,
    version               BIGINT         NOT NULL DEFAULT 0,
    created_at            TIMESTAMP      NOT NULL DEFAULT now(),
    updated_at            TIMESTAMP
);

CREATE UNIQUE INDEX idx_service_code ON services (code);

-- Products
CREATE TABLE products (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code           VARCHAR(30)    NOT NULL UNIQUE,
    name           VARCHAR(100)   NOT NULL,
    stock_quantity INT            NOT NULL DEFAULT 0,
    price          NUMERIC(10,2)  NOT NULL,
    active         BOOLEAN        NOT NULL DEFAULT TRUE,
    version        BIGINT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMP      NOT NULL DEFAULT now(),
    updated_at     TIMESTAMP
);

CREATE UNIQUE INDEX idx_product_code ON products (code);

-- Shift Definitions (global shift time ranges)
CREATE TABLE shift_definitions (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    shift_type VARCHAR(20) NOT NULL UNIQUE,
    start_time TIME        NOT NULL,
    end_time   TIME        NOT NULL
);

-- Shift Assignments (weekly recurring pattern per employee)
CREATE TABLE shift_assignments (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id UUID        NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    day_of_week VARCHAR(20) NOT NULL,
    shift_type  VARCHAR(20) NOT NULL,
    UNIQUE (employee_id, day_of_week)
);

-- Shift Overrides (one-off date override for an employee)
CREATE TABLE shift_overrides (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id UUID        NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    date        DATE        NOT NULL,
    shift_type  VARCHAR(20) NOT NULL,
    UNIQUE (employee_id, date)
);

-- Vacation Periods
CREATE TABLE vacation_periods (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id UUID NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    start_date  DATE NOT NULL,
    end_date    DATE NOT NULL,
    note        VARCHAR(255)
);

CREATE INDEX idx_vacation_employee ON vacation_periods (employee_id);
CREATE INDEX idx_vacation_dates    ON vacation_periods (start_date, end_date);

-- Salon Working Hours (per day-of-week)
CREATE TABLE salon_working_hours (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    day_of_week        VARCHAR(20) NOT NULL UNIQUE,
    open               BOOLEAN     NOT NULL DEFAULT TRUE,
    first_shift_start  TIME,
    first_shift_end    TIME,
    second_shift_start TIME,
    second_shift_end   TIME,
    note               VARCHAR(255)
);

-- Salon Special Days (holiday / exception dates)
CREATE TABLE salon_special_days (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    date               DATE    NOT NULL UNIQUE,
    open               BOOLEAN NOT NULL DEFAULT TRUE,
    first_shift_start  TIME,
    first_shift_end    TIME,
    second_shift_start TIME,
    second_shift_end   TIME,
    note               VARCHAR(255)
);

-- Appointments
CREATE TABLE appointments (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    client_id                UUID           NOT NULL REFERENCES clients(id),
    employee_id              UUID           NOT NULL REFERENCES employees(id),
    service_id               UUID           NOT NULL REFERENCES services(id),
    start_time               TIMESTAMP      NOT NULL,
    base_duration_minutes    INT            NOT NULL,
    adjustment_minutes       INT            NOT NULL DEFAULT 0,
    service_price_at_booking NUMERIC(10,2)  NOT NULL,
    status                   VARCHAR(20)    NOT NULL DEFAULT 'SCHEDULED',
    note                     TEXT,
    unique_confirm_token     VARCHAR(36)    UNIQUE,
    version                  BIGINT         NOT NULL DEFAULT 0,
    created_at               TIMESTAMP      NOT NULL DEFAULT now(),
    updated_at               TIMESTAMP
);

CREATE INDEX idx_appt_employee_start   ON appointments (employee_id, start_time);
CREATE INDEX idx_appt_status           ON appointments (status);
CREATE INDEX idx_appt_start_time       ON appointments (start_time);
CREATE UNIQUE INDEX idx_appt_token     ON appointments (unique_confirm_token);

-- Invoices
CREATE TABLE invoices (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_number  VARCHAR(30)   NOT NULL UNIQUE,
    appointment_id  UUID          NOT NULL REFERENCES appointments(id),
    invoice_date    TIMESTAMP     NOT NULL DEFAULT now(),
    total_amount    NUMERIC(12,2) NOT NULL DEFAULT 0,
    payment_method  VARCHAR(20)   NOT NULL,
    notes           TEXT
);

CREATE UNIQUE INDEX idx_invoice_number ON invoices (invoice_number);
CREATE INDEX idx_invoice_date          ON invoices (invoice_date);

-- Invoice Line Items
CREATE TABLE invoice_line_items (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_id         UUID          NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    item_type          VARCHAR(20)   NOT NULL,
    item_name          VARCHAR(100)  NOT NULL,
    reference_id       UUID,
    quantity           INT           NOT NULL,
    unit_price_at_sale NUMERIC(10,2) NOT NULL,
    subtotal           NUMERIC(12,2) NOT NULL
);

-- Notifications (SMS reminders — token lives on the Appointment entity)
CREATE TABLE notifications (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id UUID        NOT NULL REFERENCES appointments(id),
    scheduled_time TIMESTAMP   NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    sent_at        TIMESTAMP
);

CREATE INDEX idx_notification_status    ON notifications (status);
CREATE INDEX idx_notification_scheduled ON notifications (scheduled_time);
