-- Five additional development-only doctor accounts, each with a verified
-- profile and a weekly schedule. Password for all five: Doctor@123
-- Local demos only; remove before any shared deployment.
INSERT INTO specialty(name) VALUES ('Orthopedics'),('Neurology'),('ENT'),('Gynecology')
ON CONFLICT (name) DO NOTHING;

INSERT INTO app_user(email,password_hash,full_name,role) VALUES
 ('dr.ananya@medibook.local','$2a$10$gT83kN5I2Ox8LgNcRrIqueZ30sH5Fz5C0xDhO8QoKfs0Id95wR0Gi','Dr. Ananya Rao','DOCTOR'),
 ('dr.rohan@medibook.local','$2a$10$gT83kN5I2Ox8LgNcRrIqueZ30sH5Fz5C0xDhO8QoKfs0Id95wR0Gi','Dr. Rohan Kulkarni','DOCTOR'),
 ('dr.priya@medibook.local','$2a$10$gT83kN5I2Ox8LgNcRrIqueZ30sH5Fz5C0xDhO8QoKfs0Id95wR0Gi','Dr. Priya Nair','DOCTOR'),
 ('dr.vikram@medibook.local','$2a$10$gT83kN5I2Ox8LgNcRrIqueZ30sH5Fz5C0xDhO8QoKfs0Id95wR0Gi','Dr. Vikram Singh','DOCTOR'),
 ('dr.sneha@medibook.local','$2a$10$gT83kN5I2Ox8LgNcRrIqueZ30sH5Fz5C0xDhO8QoKfs0Id95wR0Gi','Dr. Sneha Deshpande','DOCTOR')
ON CONFLICT (email) DO NOTHING;

INSERT INTO doctor_profile(user_id,specialty_id,qualifications,experience_years,consultation_fee,location,bio,verified,manual_confirmation)
SELECT u.id, s.id, v.qualifications, v.experience, v.fee, v.location, v.bio, true, false
FROM (VALUES
 ('dr.ananya@medibook.local','Orthopedics','MBBS, MS Orthopedics',10,800.00,'Pune','Dr. Ananya Rao treats joint, bone and sports injuries with a focus on non-surgical recovery plans.'),
 ('dr.rohan@medibook.local','Neurology','MBBS, DM Neurology',14,1200.00,'Mumbai','Dr. Rohan Kulkarni manages headaches, epilepsy and nerve disorders with clear, step-by-step care.'),
 ('dr.priya@medibook.local','Pediatrics','MBBS, MD Pediatrics',8,600.00,'Bengaluru','Dr. Priya Nair provides friendly care for children from newborns to teens, including vaccinations.'),
 ('dr.vikram@medibook.local','ENT','MBBS, MS ENT',11,700.00,'Delhi','Dr. Vikram Singh treats ear, nose and throat conditions, sinus problems and hearing concerns.'),
 ('dr.sneha@medibook.local','Gynecology','MBBS, MS Obstetrics & Gynecology',13,1000.00,'Nagpur','Dr. Sneha Deshpande offers women''s health consultations, pregnancy care and routine check-ups.')
) AS v(email,specialty,qualifications,experience,fee,location,bio)
JOIN app_user u ON u.email = v.email
JOIN specialty s ON s.name = v.specialty
ON CONFLICT (user_id) DO NOTHING;

-- Weekly schedules: 30-minute slots, break inside working hours, Monday-Saturday coverage.
INSERT INTO doctor_availability(doctor_id,day_of_week,start_time,end_time,slot_minutes,break_start,break_end)
SELECT u.id, v.day, v.st::time, v.et::time, v.mins, v.bs::time, v.be::time
FROM (VALUES
 ('dr.ananya@medibook.local','MONDAY','10:00','14:00',30,'12:00','12:30'),
 ('dr.ananya@medibook.local','WEDNESDAY','10:00','14:00',30,'12:00','12:30'),
 ('dr.ananya@medibook.local','FRIDAY','15:00','19:00',30,'17:00','17:30'),
 ('dr.rohan@medibook.local','TUESDAY','09:00','13:00',30,'11:00','11:30'),
 ('dr.rohan@medibook.local','THURSDAY','09:00','13:00',30,'11:00','11:30'),
 ('dr.rohan@medibook.local','SATURDAY','10:00','14:00',30,'12:00','12:30'),
 ('dr.priya@medibook.local','MONDAY','16:00','20:00',30,'18:00','18:30'),
 ('dr.priya@medibook.local','TUESDAY','16:00','20:00',30,'18:00','18:30'),
 ('dr.priya@medibook.local','THURSDAY','16:00','20:00',30,'18:00','18:30'),
 ('dr.priya@medibook.local','SATURDAY','09:00','13:00',30,'11:00','11:30'),
 ('dr.vikram@medibook.local','MONDAY','09:00','12:00',30,'10:30','11:00'),
 ('dr.vikram@medibook.local','WEDNESDAY','14:00','18:00',30,'16:00','16:30'),
 ('dr.vikram@medibook.local','FRIDAY','09:00','12:00',30,'10:30','11:00'),
 ('dr.sneha@medibook.local','TUESDAY','11:00','15:00',30,'13:00','13:30'),
 ('dr.sneha@medibook.local','WEDNESDAY','09:00','13:00',30,'11:00','11:30'),
 ('dr.sneha@medibook.local','FRIDAY','11:00','15:00',30,'13:00','13:30'),
 ('dr.sneha@medibook.local','SATURDAY','14:00','18:00',30,'16:00','16:30')
) AS v(email,day,st,et,mins,bs,be)
JOIN app_user u ON u.email = v.email
WHERE NOT EXISTS (SELECT 1 FROM doctor_availability a WHERE a.doctor_id = u.id AND a.day_of_week = v.day);
