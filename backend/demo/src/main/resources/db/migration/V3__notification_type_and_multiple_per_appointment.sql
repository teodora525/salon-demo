-- Support multiple notifications per appointment (24h + 3h reminders)
ALTER TABLE notifications ADD COLUMN notification_type VARCHAR(20) DEFAULT 'REMINDER_24H';

-- Prevent duplicate notifications of the same type for the same appointment
CREATE UNIQUE INDEX idx_notification_appt_type ON notifications (appointment_id, notification_type);
