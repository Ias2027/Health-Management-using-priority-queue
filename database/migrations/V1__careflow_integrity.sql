-- CareFlow integrity migration for existing MySQL 8 installations.
-- Back up the database before applying. This migration deliberately does not
-- delete or merge patient or appointment records.
--
-- Preflight: resolve every listed scheduled conflict with authorized staff
-- before adding the unique slot key. No appointment rows are changed here.
-- Review missing, malformed, and duplicate patient phone numbers first.
-- Do not delete or merge records automatically; reconcile each case with staff.
-- SELECT id, name, phone FROM patients WHERE phone IS NULL OR phone NOT REGEXP '^[6-9][0-9]{9}$';
-- SELECT phone, COUNT(*) AS records, GROUP_CONCAT(id ORDER BY id) AS patient_ids
-- FROM patients WHERE phone IS NOT NULL GROUP BY phone HAVING COUNT(*) > 1;
-- SELECT doctor_id, appointment_date, appointment_time, COUNT(*) AS bookings
-- FROM appointments WHERE status = 'Scheduled'
-- GROUP BY doctor_id, appointment_date, appointment_time HAVING COUNT(*) > 1;
-- SELECT patient_id, appointment_date, appointment_time, COUNT(*) AS bookings
-- FROM appointments WHERE status = 'Scheduled'
-- GROUP BY patient_id, appointment_date, appointment_time HAVING COUNT(*) > 1;

ALTER TABLE patients
    MODIFY severity ENUM('Critical', 'High', 'Medium', 'Low', 'Pending Review') NOT NULL,
    MODIFY phone VARCHAR(15) NOT NULL,
    ADD UNIQUE KEY uq_patient_phone (phone);

ALTER TABLE appointments
    ADD COLUMN active_slot TINYINT
        GENERATED ALWAYS AS (CASE WHEN status = 'Scheduled' THEN 1 ELSE NULL END) STORED,
    ADD UNIQUE KEY uq_appointment_active_slot
        (doctor_id, appointment_date, appointment_time, active_slot),
    ADD UNIQUE KEY uq_patient_active_slot
        (patient_id, appointment_date, appointment_time, active_slot);