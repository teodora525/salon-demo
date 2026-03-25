\encoding UTF8
-- =====================================================
-- Seed Script - Kika Salon Management System
-- Clears all data and inserts testable values
-- Run against: salon-app (PostgreSQL)
-- =====================================================

-- -----------------------------------------------------
-- 1. CLEAR ALL TABLES (cascade handles FK order)
-- -----------------------------------------------------
TRUNCATE
    notifications,
    invoice_line_items,
    invoices,
    appointments,
    vacation_periods,
    shift_overrides,
    shift_assignments,
    shift_definitions,
    salon_special_days,
    salon_working_hours,
    products,
    services,
    clients,
    employees,
    salon_configuration
CASCADE;

-- -----------------------------------------------------
-- 2. SALON CONFIGURATION
--    admin_pin_hash is a placeholder — AdminPinInitializer overwrites it
--    on every startup using the ADMIN_PIN value from .env
-- -----------------------------------------------------
INSERT INTO salon_configuration (id, salon_name, admin_pin_hash) VALUES
(
    'c0000000-0000-0000-0000-000000000001',
    'Kika Salon',
    'PLACEHOLDER_OVERWRITTEN_ON_STARTUP'
);

-- -----------------------------------------------------
-- 3. SHIFT DEFINITIONS
-- -----------------------------------------------------
INSERT INTO shift_definitions (id, shift_type, start_time, end_time) VALUES
('d0000000-0000-0000-0000-000000000001', 'FIRST_SHIFT',  '08:00', '14:00'),
('d0000000-0000-0000-0000-000000000002', 'SECOND_SHIFT', '14:00', '20:00'),
('d0000000-0000-0000-0000-000000000003', 'BOTH_SHIFT',   '08:00', '20:00'),
('d0000000-0000-0000-0000-000000000004', 'NOT_WORKING',  '00:00', '00:00');

-- -----------------------------------------------------
-- 4. SALON WORKING HOURS (Mon-Sat open, Sun closed)
-- -----------------------------------------------------
INSERT INTO salon_working_hours (id, day_of_week, open, first_shift_start, first_shift_end, second_shift_start, second_shift_end) VALUES
('a1000000-0000-0000-0000-000000000001', 'MONDAY',    TRUE,  '08:00', '14:00', '14:00', '20:00'),
('a1000000-0000-0000-0000-000000000002', 'TUESDAY',   TRUE,  '08:00', '14:00', '14:00', '20:00'),
('a1000000-0000-0000-0000-000000000003', 'WEDNESDAY', TRUE,  '08:00', '14:00', '14:00', '20:00'),
('a1000000-0000-0000-0000-000000000004', 'THURSDAY',  TRUE,  '08:00', '14:00', '14:00', '20:00'),
('a1000000-0000-0000-0000-000000000005', 'FRIDAY',    TRUE,  '08:00', '14:00', '14:00', '20:00'),
('a1000000-0000-0000-0000-000000000006', 'SATURDAY',  TRUE,  '08:00', '14:00', NULL,    NULL),
('a1000000-0000-0000-0000-000000000007', 'SUNDAY',    FALSE, NULL,    NULL,    NULL,    NULL);

-- -----------------------------------------------------
-- 5. EMPLOYEES
-- -----------------------------------------------------
INSERT INTO employees (id, first_name, last_name, phone_number, role, max_concurrent_appts, date_of_birth, patron_saint_day, active, version, created_at) VALUES
(
    'e0000000-0000-0000-0000-000000000001',
    'Ana',    'Petrovic',    '+38163100001', 'ADMINISTRATOR',         3, '1985-04-12', 'Djurdjevdan', TRUE, 0, now()
),
(
    'e0000000-0000-0000-0000-000000000002',
    'Milica', 'Jovanovic',   '+38163100002', 'HAIRDRESSER',           3, '1992-09-25', 'Mitrovdan',   TRUE, 0, now()
),
(
    'e0000000-0000-0000-0000-000000000003',
    'Jovana', 'Nikolic',     '+38163100003', 'ASSISTANT_HAIRDRESSER', 2, '1998-03-07', 'Arandjel',    TRUE, 0, now()
);

-- -----------------------------------------------------
-- 6. SHIFT ASSIGNMENTS (weekly recurring pattern)
--    Ana:    Mon-Sat FIRST_SHIFT
--    Milica: Mon-Fri SECOND_SHIFT, Sat-Sun NOT_WORKING
--    Jovana: Mon-Wed BOTH_SHIFT, Thu-Fri FIRST_SHIFT, Sat-Sun NOT_WORKING
-- -----------------------------------------------------
INSERT INTO shift_assignments (id, employee_id, day_of_week, shift_type) VALUES
-- Ana
('a2100000-0000-0000-0000-000000000001', 'e0000000-0000-0000-0000-000000000001', 'MONDAY',    'FIRST_SHIFT'),
('a2100000-0000-0000-0000-000000000002', 'e0000000-0000-0000-0000-000000000001', 'TUESDAY',   'FIRST_SHIFT'),
('a2100000-0000-0000-0000-000000000003', 'e0000000-0000-0000-0000-000000000001', 'WEDNESDAY', 'FIRST_SHIFT'),
('a2100000-0000-0000-0000-000000000004', 'e0000000-0000-0000-0000-000000000001', 'THURSDAY',  'FIRST_SHIFT'),
('a2100000-0000-0000-0000-000000000005', 'e0000000-0000-0000-0000-000000000001', 'FRIDAY',    'FIRST_SHIFT'),
('a2100000-0000-0000-0000-000000000006', 'e0000000-0000-0000-0000-000000000001', 'SATURDAY',  'FIRST_SHIFT'),
('a2100000-0000-0000-0000-000000000007', 'e0000000-0000-0000-0000-000000000001', 'SUNDAY',    'NOT_WORKING'),
-- Milica
('a2200000-0000-0000-0000-000000000001', 'e0000000-0000-0000-0000-000000000002', 'MONDAY',    'SECOND_SHIFT'),
('a2200000-0000-0000-0000-000000000002', 'e0000000-0000-0000-0000-000000000002', 'TUESDAY',   'SECOND_SHIFT'),
('a2200000-0000-0000-0000-000000000003', 'e0000000-0000-0000-0000-000000000002', 'WEDNESDAY', 'SECOND_SHIFT'),
('a2200000-0000-0000-0000-000000000004', 'e0000000-0000-0000-0000-000000000002', 'THURSDAY',  'SECOND_SHIFT'),
('a2200000-0000-0000-0000-000000000005', 'e0000000-0000-0000-0000-000000000002', 'FRIDAY',    'SECOND_SHIFT'),
('a2200000-0000-0000-0000-000000000006', 'e0000000-0000-0000-0000-000000000002', 'SATURDAY',  'NOT_WORKING'),
('a2200000-0000-0000-0000-000000000007', 'e0000000-0000-0000-0000-000000000002', 'SUNDAY',    'NOT_WORKING'),
-- Jovana
('a2300000-0000-0000-0000-000000000001', 'e0000000-0000-0000-0000-000000000003', 'MONDAY',    'BOTH_SHIFT'),
('a2300000-0000-0000-0000-000000000002', 'e0000000-0000-0000-0000-000000000003', 'TUESDAY',   'BOTH_SHIFT'),
('a2300000-0000-0000-0000-000000000003', 'e0000000-0000-0000-0000-000000000003', 'WEDNESDAY', 'BOTH_SHIFT'),
('a2300000-0000-0000-0000-000000000004', 'e0000000-0000-0000-0000-000000000003', 'THURSDAY',  'FIRST_SHIFT'),
('a2300000-0000-0000-0000-000000000005', 'e0000000-0000-0000-0000-000000000003', 'FRIDAY',    'FIRST_SHIFT'),
('a2300000-0000-0000-0000-000000000006', 'e0000000-0000-0000-0000-000000000003', 'SATURDAY',  'NOT_WORKING'),
('a2300000-0000-0000-0000-000000000007', 'e0000000-0000-0000-0000-000000000003', 'SUNDAY',    'NOT_WORKING');

-- -----------------------------------------------------
-- 7. VACATION PERIOD (Jovana off Mar 30 - Apr 4)
-- -----------------------------------------------------
INSERT INTO vacation_periods (id, employee_id, start_date, end_date, note) VALUES
(
    'a3000000-0000-0000-0000-000000000001',
    'e0000000-0000-0000-0000-000000000003',
    '2026-03-30',
    '2026-04-04',
    'Proljece odmor'
);

-- -----------------------------------------------------
-- 8. CLIENTS
-- -----------------------------------------------------
INSERT INTO clients (id, first_name, last_name, phone_number, email, gender, date_of_birth, hairdresser_notes, active, version, created_at) VALUES
(
    'c0000001-0000-0000-0000-000000000001',
    'Marija',  'Stojanovic', '+38164200001', 'marija.s@email.com', 'FEMALE', '1990-06-15',
    'Preferira hladne nijanse. Alergija na ammonia boje.', TRUE, 0, now()
),
(
    'c0000001-0000-0000-0000-000000000002',
    'Stefan',  'Markovic',   '+38164200002', 'stefan.m@email.com', 'MALE',   '1988-11-03',
    NULL, TRUE, 0, now()
),
(
    'c0000001-0000-0000-0000-000000000003',
    'Jelena',  'Ilic',       '+38164200003', NULL,                 'FEMALE', '1995-02-20',
    'Redovan klijent. Voli kratku frizuru.', TRUE, 0, now()
),
(
    'c0000001-0000-0000-0000-000000000004',
    'Nikola',  'Djordjevic', '+38164200004', 'nikola.d@email.com', 'MALE',   '2000-07-08',
    NULL, TRUE, 0, now()
),
(
    'c0000001-0000-0000-0000-000000000005',
    'Dragana', 'Vasic',      '+38164200005', 'dragana.v@email.com','FEMALE', '1982-12-30',
    'Obavezno nazvati dan ranije.', TRUE, 0, now()
);

-- -----------------------------------------------------
-- 9. SERVICES
-- -----------------------------------------------------
INSERT INTO services (id, code, name, price, base_duration_minutes, active, version, created_at) VALUES
('a4000000-0000-0000-0000-000000000001', 'SISANJE-Z', 'Zensko sisanje',          1800.00, 45,  TRUE, 0, now()),
('a4000000-0000-0000-0000-000000000002', 'SISANJE-M', 'Musko sisanje',            900.00, 30,  TRUE, 0, now()),
('a4000000-0000-0000-0000-000000000003', 'BOJENJE',   'Bojenje kose (cela kosa)',4500.00, 90,  TRUE, 0, now()),
('a4000000-0000-0000-0000-000000000004', 'PRANJE',    'Pranje i feniranje',      1200.00, 30,  TRUE, 0, now()),
('a4000000-0000-0000-0000-000000000005', 'KERATIN',   'Keratin tretman',         8000.00, 120, TRUE, 0, now());

-- -----------------------------------------------------
-- 10. PRODUCTS
-- -----------------------------------------------------
INSERT INTO products (id, code, name, stock_quantity, price, active, version, created_at) VALUES
('a5000000-0000-0000-0000-000000000001', 'LOREAL-SMP', 'LOreal Shampoo Pro 500ml',  20, 1500.00, TRUE, 0, now()),
('a5000000-0000-0000-0000-000000000002', 'WELLA-MASK', 'Wella Maska za kosu 250ml', 15, 2200.00, TRUE, 0, now()),
('a5000000-0000-0000-0000-000000000003', 'TIGI-WAX',   'TIGI Bed Head Wax 100ml',    8,  950.00, TRUE, 0, now());

-- -----------------------------------------------------
-- 11. APPOINTMENTS
--     Past: 3 COMPLETED, 1 NO_SHOW, 1 CANCELLED
--     Upcoming: 2 SCHEDULED, 1 CONFIRMED
-- -----------------------------------------------------
INSERT INTO appointments (
    id, client_id, employee_id, service_id,
    start_time, base_duration_minutes, adjustment_minutes,
    service_price_at_booking, status, note,
    unique_confirm_token, version, created_at
) VALUES
-- Past completed
(
    'a6000000-0000-0000-0000-000000000001',
    'c0000001-0000-0000-0000-000000000001',
    'e0000000-0000-0000-0000-000000000001',
    'a4000000-0000-0000-0000-000000000001',
    '2026-03-10 09:00:00', 45, 0, 1800.00,
    'COMPLETED', NULL,
    '00000000-0000-0000-0000-000000000001',
    0, now()
),
(
    'a6000000-0000-0000-0000-000000000002',
    'c0000001-0000-0000-0000-000000000002',
    'e0000000-0000-0000-0000-000000000002',
    'a4000000-0000-0000-0000-000000000002',
    '2026-03-11 15:00:00', 30, 0, 900.00,
    'COMPLETED', 'Klijent dosao 5 minuta kasno.',
    '00000000-0000-0000-0000-000000000002',
    0, now()
),
(
    'a6000000-0000-0000-0000-000000000003',
    'c0000001-0000-0000-0000-000000000003',
    'e0000000-0000-0000-0000-000000000001',
    'a4000000-0000-0000-0000-000000000003',
    '2026-03-12 10:00:00', 90, 15, 4500.00,
    'COMPLETED', 'Dodat keratin serum.',
    '00000000-0000-0000-0000-000000000003',
    0, now()
),
-- Past no-show
(
    'a6000000-0000-0000-0000-000000000004',
    'c0000001-0000-0000-0000-000000000004',
    'e0000000-0000-0000-0000-000000000002',
    'a4000000-0000-0000-0000-000000000002',
    '2026-03-14 16:00:00', 30, 0, 900.00,
    'NO_SHOW', NULL,
    '00000000-0000-0000-0000-000000000004',
    0, now()
),
-- Past cancelled
(
    'a6000000-0000-0000-0000-000000000005',
    'c0000001-0000-0000-0000-000000000005',
    'e0000000-0000-0000-0000-000000000001',
    'a4000000-0000-0000-0000-000000000004',
    '2026-03-17 08:30:00', 30, 0, 1200.00,
    'CANCELLED', 'Klijentkinja otkazala telefonom.',
    '00000000-0000-0000-0000-000000000005',
    0, now()
),
-- Upcoming confirmed
(
    'a6000000-0000-0000-0000-000000000006',
    'c0000001-0000-0000-0000-000000000001',
    'e0000000-0000-0000-0000-000000000002',
    'a4000000-0000-0000-0000-000000000003',
    '2026-03-24 14:00:00', 90, 0, 4500.00,
    'CONFIRMED', NULL,
    '00000000-0000-0000-0000-000000000006',
    0, now()
),
-- Upcoming scheduled
(
    'a6000000-0000-0000-0000-000000000007',
    'c0000001-0000-0000-0000-000000000003',
    'e0000000-0000-0000-0000-000000000001',
    'a4000000-0000-0000-0000-000000000005',
    '2026-03-25 09:00:00', 120, 0, 8000.00,
    'SCHEDULED', NULL,
    '00000000-0000-0000-0000-000000000007',
    0, now()
),
(
    'a6000000-0000-0000-0000-000000000008',
    'c0000001-0000-0000-0000-000000000002',
    'e0000000-0000-0000-0000-000000000001',
    'a4000000-0000-0000-0000-000000000001',
    '2026-03-26 11:00:00', 45, 0, 1800.00,
    'SCHEDULED', NULL,
    '00000000-0000-0000-0000-000000000008',
    0, now()
);

-- -----------------------------------------------------
-- 12. INVOICES + LINE ITEMS (3 completed appointments)
-- -----------------------------------------------------

-- Invoice 1: service only
INSERT INTO invoices (id, invoice_number, appointment_id, invoice_date, total_amount, payment_method) VALUES
(
    'a7000000-0000-0000-0000-000000000001',
    'INV-2026-0001',
    'a6000000-0000-0000-0000-000000000001',
    '2026-03-10 09:50:00',
    1800.00, 'CASH'
);
INSERT INTO invoice_line_items (id, invoice_id, item_type, item_name, reference_id, quantity, unit_price_at_sale, subtotal) VALUES
(
    'a8000000-0000-0000-0000-000000000001',
    'a7000000-0000-0000-0000-000000000001',
    'SERVICE', 'Zensko sisanje',
    'a4000000-0000-0000-0000-000000000001',
    1, 1800.00, 1800.00
);

-- Invoice 2: service + 2 products
INSERT INTO invoices (id, invoice_number, appointment_id, invoice_date, total_amount, payment_method) VALUES
(
    'a7000000-0000-0000-0000-000000000002',
    'INV-2026-0002',
    'a6000000-0000-0000-0000-000000000002',
    '2026-03-11 15:35:00',
    3350.00, 'CREDIT_CARD'
);
INSERT INTO invoice_line_items (id, invoice_id, item_type, item_name, reference_id, quantity, unit_price_at_sale, subtotal) VALUES
(
    'a8000000-0000-0000-0000-000000000002',
    'a7000000-0000-0000-0000-000000000002',
    'SERVICE', 'Musko sisanje',
    'a4000000-0000-0000-0000-000000000002',
    1, 900.00, 900.00
),
(
    'a8000000-0000-0000-0000-000000000003',
    'a7000000-0000-0000-0000-000000000002',
    'PRODUCT', 'TIGI Bed Head Wax 100ml',
    'a5000000-0000-0000-0000-000000000003',
    1, 950.00, 950.00
),
(
    'a8000000-0000-0000-0000-000000000004',
    'a7000000-0000-0000-0000-000000000002',
    'PRODUCT', 'LOreal Shampoo Pro 500ml',
    'a5000000-0000-0000-0000-000000000001',
    1, 1500.00, 1500.00
);

-- Invoice 3: service only
INSERT INTO invoices (id, invoice_number, appointment_id, invoice_date, total_amount, payment_method, notes) VALUES
(
    'a7000000-0000-0000-0000-000000000003',
    'INV-2026-0003',
    'a6000000-0000-0000-0000-000000000003',
    '2026-03-12 11:55:00',
    4500.00, 'CASH',
    'Placeno u gotovini.'
);
INSERT INTO invoice_line_items (id, invoice_id, item_type, item_name, reference_id, quantity, unit_price_at_sale, subtotal) VALUES
(
    'a8000000-0000-0000-0000-000000000005',
    'a7000000-0000-0000-0000-000000000003',
    'SERVICE', 'Bojenje kose (cela kosa)',
    'a4000000-0000-0000-0000-000000000003',
    1, 4500.00, 4500.00
);

-- -----------------------------------------------------
-- 13. NOTIFICATIONS (SMS reminders for upcoming appts)
-- -----------------------------------------------------
INSERT INTO notifications (id, appointment_id, scheduled_time, status) VALUES
(
    'a9000000-0000-0000-0000-000000000001',
    'a6000000-0000-0000-0000-000000000006',
    '2026-03-23 14:00:00', 'PENDING'
),
(
    'a9000000-0000-0000-0000-000000000002',
    'a6000000-0000-0000-0000-000000000007',
    '2026-03-24 09:00:00', 'PENDING'
);

-- -----------------------------------------------------
-- 14. SALON SPECIAL DAY (Easter Monday - salon closed)
-- -----------------------------------------------------
INSERT INTO salon_special_days (id, date, open, note) VALUES
(
    'b0000000-0000-0000-0000-000000000001',
    '2026-04-06',
    FALSE,
    'Uskrsni ponedeljak - salon zatvoren'
);
