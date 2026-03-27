-- Insert the singleton salon_configuration row if it doesn't exist.
-- admin_pin_hash is a placeholder — AdminPinInitializer overwrites it on every startup.
INSERT INTO salon_configuration (id, salon_name, admin_pin_hash)
VALUES ('c0000000-0000-0000-0000-000000000001', 'Kika Salon', 'PLACEHOLDER_OVERWRITTEN_ON_STARTUP')
ON CONFLICT DO NOTHING;
