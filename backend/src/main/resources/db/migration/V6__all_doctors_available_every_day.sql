-- Make every doctor bookable on every day of the week (development data only).
-- For each doctor and each weekday that has no working hours yet, add
-- 09:00-18:00 with 30-minute slots and a 13:00-14:00 lunch break.
-- Days that already have working hours are left unchanged.
INSERT INTO doctor_availability(doctor_id,day_of_week,start_time,end_time,slot_minutes,break_start,break_end)
SELECT d.user_id, days.day, TIME '09:00', TIME '18:00', 30, TIME '13:00', TIME '14:00'
FROM doctor_profile d
CROSS JOIN (VALUES ('MONDAY'),('TUESDAY'),('WEDNESDAY'),('THURSDAY'),('FRIDAY'),('SATURDAY'),('SUNDAY')) AS days(day)
WHERE NOT EXISTS (
    SELECT 1 FROM doctor_availability a
    WHERE a.doctor_id = d.user_id AND a.day_of_week = days.day
);
